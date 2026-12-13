package javassist.bytecode;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import junit.framework.TestCase;

/**
 * Regression tests for the class-name bookkeeping in
 * {@link PermittedSubclassesAttribute}.
 */
public class PermittedSubclassesAttributeTest extends TestCase {

    private PermittedSubclassesAttribute attribute(ClassFile cf) {
        PermittedSubclassesAttribute attr =
            new PermittedSubclassesAttribute(cf.getConstPool());
        attr.addClass("demo.Circle");
        attr.addClass("demo.Square");
        cf.addAttribute(attr);
        return attr;
    }

    /**
     * getRefClasses() must only collect the referenced classes; it must not
     * apply the map to the attribute or add entries to its constant pool.
     */
    public void testGetRefClassesCollectsWithoutMutating() throws Exception {
        ClassFile cf = new ClassFile(false, "demo/Shape", "java/lang/Object");
        PermittedSubclassesAttribute attr = attribute(cf);
        List<String> before = attr.getPermittedSubclasses();
        int poolSizeBefore = cf.getConstPool().getSize();
        final List<String> requested = new ArrayList<>();

        Map<String, String> refs = new LinkedHashMap<String, String>() {
            private static final long serialVersionUID = 1L;

            @Override
            public String get(Object key) {
                requested.add((String)key);
                return null;
            }
        };

        attr.getRefClasses(refs);

        assertEquals(Arrays.asList("demo/Circle", "demo/Square"), requested);
        assertEquals(before, attr.getPermittedSubclasses());
        assertEquals(poolSizeBefore, cf.getConstPool().getSize());
    }

    /**
     * copy() must translate the permitted subclass names through the supplied
     * class-name map, like the other class-file attributes do.
     */
    public void testCopyAppliesClassNameMapping() throws Exception {
        ClassFile cf = new ClassFile(false, "demo/Shape", "java/lang/Object");
        PermittedSubclassesAttribute attr = attribute(cf);
        ConstPool newPool = new ConstPool("demo/Shape");
        Map<String, String> classnames = new HashMap<>();
        classnames.put("demo/Circle", "demo/Rect");

        PermittedSubclassesAttribute copy =
            (PermittedSubclassesAttribute)attr.copy(newPool, classnames);

        assertEquals(Arrays.asList("demo.Rect", "demo.Square"),
                     copy.getPermittedSubclasses());
    }
}
