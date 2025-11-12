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

            // Etapa 4: Geração de Código Assembly
            System.out.println("\n🔹 Etapa 4: Geração de Código Assembly...");
            CodeGenerator codegen = new CodeGenerator(tabela); // ✅ recebe SymbolTable
            List<String> assemblyLines = codegen.generate(program); // ✅ recebe lista de statements

            System.out.println("\n✅ Código Assembly Gerado:\n");
            for (String line : assemblyLines) {
                System.out.println(line);
            }

            // Etapa 5: Execução do Assembly
            System.out.println("\n🔹 Etapa 5: Execução do Assembly...");
            VirtualMachine vm = new VirtualMachine(assemblyLines);
            vm.run();

            System.out.println("\n✅ Compilação e execução concluídas com sucesso!");

        } catch (IOException e) {
            System.err.println("❌ Erro ao ler o arquivo de entrada: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("❌ Erro durante a compilação: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
