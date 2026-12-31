package test3;

public class ParamAnno {
    public @interface ClassOnly {}

    public class Inner {
        public Inner(@Deprecated String first, long middle, @ClassOnly int[] last) {}

        public void method(@Deprecated ParamAnno owner, String value) {}
    }

    public static class StaticNested {
        public StaticNested(@Deprecated ParamAnno owner, String value) {}
    }

    public int foo(int i, String s, ParamAnno pa, double d) {
        return i + 1;
    }

    public void bar() {} 
}
