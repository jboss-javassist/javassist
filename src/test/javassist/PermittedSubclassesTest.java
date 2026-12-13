package javassist;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.List;

import javassist.bytecode.ClassFile;
import javassist.bytecode.PermittedSubclassesAttribute;

import junit.framework.TestCase;

/**
 * Regression tests for Issue #530.
 *
 * <p>{@link PermittedSubclassesAttribute#write(DataOutputStream)} used to call
 * {@code ConstPool.addClassInfo()} for every permitted subclass while the class
 * file was already being serialized.  Since {@link ClassFile#write(DataOutputStream)}
 * writes the constant pool before the attributes, an entry added there could never
 * be written out.  After {@link ClassFile#renameClass(String, String)} renamed a
 * permitted subclass, the write-time lookup missed the renamed entry (the constant
 * pool dedup cache is stale for entries renamed while it is still null) and the
 * attribute was rewritten with a fresh index pointing past the end of the pool.
 * The JVM then rejected the produced class with
 * {@code ClassFormatError: Permitted subclass class_info_index N has bad constant type}.
 *
 * <p>Now the write() override only serializes the stored indexes and never
 * modifies the constant pool.
 *
 * <p>Note: {@link PermittedSubclassesAttribute#getPermittedSubclasses()} returns
 * class names in the dotted form used by {@code ConstPool.getClassInfo(int)}.
 */
public class PermittedSubclassesTest extends TestCase {

    /**
     * Writes the class file and immediately re-reads it, so that the constant
     * pool of the returned object is built by read() — like every ClassFile
     * obtained through a ClassPool — rather than by addItem().
     *
     * <p>Also asserts that serializing the class file does not grow the
     * constant pool: the pool is written to the stream before the attributes,
     * so an entry added during attribute serialization would never be written
     * out (this is exactly what Issue #530 was about).
     */
    private ClassFile roundTrip(ClassFile cf) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        cf.write(new DataOutputStream(out));
        int poolSizeAfterWrite = cf.getConstPool().getSize();
        ClassFile reread =
            new ClassFile(new DataInputStream(new ByteArrayInputStream(out.toByteArray())));
        assertEquals("write() must not grow the constant pool",
                     poolSizeAfterWrite, reread.getConstPool().getSize());
        return reread;
    }

    private ClassFile shapeWithPermittedSubclasses() throws Exception {
        ClassFile cf = new ClassFile(false, "demo/Shape", "java/lang/Object");
        PermittedSubclassesAttribute attr = new PermittedSubclassesAttribute(cf.getConstPool());
        attr.addClass("demo.Circle");
        attr.addClass("demo.Square");
        cf.addAttribute(attr);
        return roundTrip(cf);
    }

    /**
     * Renaming a permitted subclass must keep every class_info index in the
     * attribute resolvable in the written constant pool.  This is the failure
     * mode of Issue #530: the write-time addClassInfo() appended an unreachable
     * entry and the attribute referenced it.
     */
    public void testRenameKeepsPermittedSubclassesResolvable() throws Exception {
        ClassFile cf = shapeWithPermittedSubclasses();

        cf.renameClass("demo/Square", "demo/Rect");

        ClassFile written = roundTrip(cf);

        PermittedSubclassesAttribute attr =
            (PermittedSubclassesAttribute) written.getAttribute(PermittedSubclassesAttribute.tag);
        assertNotNull(attr);
        List<String> subclasses = attr.getPermittedSubclasses();
        assertEquals(2, subclasses.size());
        assertTrue(subclasses.contains("demo.Circle"));
        assertTrue(subclasses.contains("demo.Rect"));
    }

    /**
     * A plain write/re-read cycle without renaming must preserve the attribute
     * as well.
     */
    public void testWriteWithoutRenameKeepsPermittedSubclassesResolvable() throws Exception {
        ClassFile cf = shapeWithPermittedSubclasses();

        ClassFile written = roundTrip(cf);

        PermittedSubclassesAttribute attr =
            (PermittedSubclassesAttribute) written.getAttribute(PermittedSubclassesAttribute.tag);
        assertNotNull(attr);
        List<String> subclasses = attr.getPermittedSubclasses();
        assertEquals(2, subclasses.size());
        assertTrue(subclasses.contains("demo.Circle"));
        assertTrue(subclasses.contains("demo.Square"));
    }
}
