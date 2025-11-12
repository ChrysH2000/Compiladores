package cf;


public enum TokenType {
    // tipos / keywords
    INTEIRO, LOGICO, CARACTERE, ENQUANTO, SE, SENAO, PARA, IMPRIMIR, VERDADE, MENTIRA,

    // literais e identificadores
    NUMBER, STRING, IDENT,

    // operadores e símbolos
    PLUS, MINUS, STAR, SLASH, MOD, POW, EQ, NEQ, GT, LT, GE, LE, AND, OR,
    ASSIGN, SEMI, LBRACE, RBRACE, LPAREN, RPAREN, COMMA,

    EOF
}
