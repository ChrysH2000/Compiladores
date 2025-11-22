package cf;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class Main {
    public static void main(String[] args) {
        try {
            // ✅ Nome fixo do arquivo de entrada
            String inputPath = "programa_exemplo.cf";

            // Lê o código-fonte do arquivo
            String sourceCode = Files.readString(Path.of(inputPath));

            // Etapa 1: Análise Léxica
            System.out.println("🔹 Etapa 1: Análise Léxica...");
            Lexer lexer = new Lexer(sourceCode);
            List<Token> tokens = lexer.tokenize();

            for (Token token : tokens) {
                System.out.println(token);
            }

            // Etapa 2: Análise Sintática
            System.out.println("\n🔹 Etapa 2: Análise Sintática...");
            Parser parser = new Parser(tokens);
            List<Stmt> program = parser.parse();
            System.out.println("Árvore sintática gerada com sucesso!");

            // Etapa 3: Análise Semântica
            System.out.println("\n🔹 Etapa 3: Análise Semântica...");
            SemanticAnalyzer sem = new SemanticAnalyzer();
            SymbolTable tabela = sem.analyze(program);
            System.out.println("Nenhum erro semântico encontrado!");

            // Etapa 4: Compilação Interna
            System.out.println("\n🔹 Etapa 4: Compilação Interna...");
            CodeGenerator codegen = new CodeGenerator(tabela);
            List<String> assemblyLines = codegen.generate(program);

            System.out.println("\n✅ Código Assembly Gerado:\n");
            for (String line : assemblyLines) {
                System.out.println(line);
            }
            VirtualMachine vm = new VirtualMachine(assemblyLines);
            vm.run();

            System.out.println("\n✅ Compilação interna concluída com sucesso!");

            System.out.println("\n🔹 Etapa 5: Geração de Assembly MIPS...");
            ASMGenerator mipsGen = new ASMGenerator(tabela);
            List<String> mipsLines = mipsGen.generate(program);

            String asmOutput = "programa.asm";
            Files.write(Path.of(asmOutput), mipsLines);

            System.out.println("\n💾 Arquivo MIPS salvo como: " + asmOutput);
            System.out.println("Use no RARS / SPIM para executar o programa.asm");
            // ------------------------------------------------------------

            System.out.println("\n✅ Compilação completa (VM + MIPS) concluída com sucesso!");

        } catch (IOException e) {
            System.err.println("❌ Erro ao ler o arquivo de entrada: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("❌ Erro durante a compilação: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
