package cf;

import java.util.*;

public abstract class Stmt {
    public static class VarDecl extends Stmt {
        public final Type type;
        public final java.util.List<Pair<String, Expr>> vars; // name, init
        public VarDecl(Type type, java.util.List<Pair<String, Expr>> vars) { this.type = type; this.vars = vars; }
    }
    public static class Assign extends Stmt {
        public final String name; public final Expr expr;
        public Assign(String name, Expr expr) { this.name = name; this.expr = expr; }
    }
    public static class Block extends Stmt {
        public final List<Stmt> stmts;
        public Block(List<Stmt> stmts) { this.stmts = stmts; }
    }
    public static class While extends Stmt {
        public final Expr cond; public final List<Stmt> body;
        public While(Expr cond, List<Stmt> body) { this.cond = cond; this.body = body; }
    }
    public static class If extends Stmt {
        public final Expr cond; public final List<Stmt> thenBranch; public final List<Stmt> elseBranch;
        public If(Expr cond, List<Stmt> thenBranch, List<Stmt> elseBranch) { this.cond = cond; this.thenBranch = thenBranch; this.elseBranch = elseBranch; }
    }
    public static class For extends Stmt {
        public final String var; public final Expr start, end, step; public final List<Stmt> body;
        public For(String var, Expr start, Expr end, Expr step, List<Stmt> body) { this.var = var; this.start = start; this.end = end; this.step = step; this.body = body; }
    }
    public static class Print extends Stmt {
        public final java.util.List<Expr> args;
        public Print(java.util.List<Expr> args) { this.args = args; }
    }
}
