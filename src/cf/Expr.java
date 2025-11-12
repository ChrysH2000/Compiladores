package cf;

public abstract class Expr {
    public Type type; // null até a análise semântica
    public static class Literal extends Expr {
        public final Object value;
        public Literal(Object value) { this.value = value; }
    }
    public static class Var extends Expr {
        public final String name;
        public Var(String name) { this.name = name; }
    }
    public static class Binary extends Expr {
        public final Expr left;
        public final Token op;
        public final Expr right;
        public Binary(Expr left, Token op, Expr right) { this.left = left; this.op = op; this.right = right; }
    }
    public static class Unary extends Expr {
        public final Token op; public final Expr expr;
        public Unary(Token op, Expr expr) { this.op = op; this.expr = expr; }
    }
    public static class Call extends Expr { // para Imprimir como função
        public final String name; public final java.util.List<Expr> args;
        public Call(String name, java.util.List<Expr> args) { this.name = name; this.args = args; }
    }
}
