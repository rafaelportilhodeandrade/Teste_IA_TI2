import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class Tradutor {
    
    private static final String ENDPOINT = "https://trabalhodeti.cognitiveservices.azure.com/";
    private static final String DEPLOYMENT = "gpt-35-turbo";
    private static final String API_KEY = System.getenv("AZURE_OPENAI_KEY"); 
    private static final String API_VERSION = "2024-02-15-preview";
    
    private static final String URL = ENDPOINT + "openai/deployments/" + DEPLOYMENT + "/chat/completions?api-version=" + API_VERSION;
    
    public static void main(String[] args) {
        if (API_KEY == null || API_KEY.isEmpty()) {
            System.err.println(" ERRO: Chave Azure OpenAI não encontrada!");
            return;
        }
        
        Scanner scanner = new Scanner(System.in);
        
        System.out.println("=== TRADUTOR AZURE OPENAI ===");
        System.out.println(" Conectado com sucesso!");
        System.out.println("Digite 'sair' para encerrar");
        System.out.println("Digite 'ajuda' para ver opções de idiomas");
        System.out.println();
        
        String modo = "pt-en";
        
        while (true) {
            System.out.printf("[Modo: %s] Digite o texto: ", getModoDescricao(modo));
            String input = scanner.nextLine().trim();
            
            if ("sair".equalsIgnoreCase(input)) {
                System.out.println("Encerrando...");
                break;
            }
            
            if ("ajuda".equalsIgnoreCase(input)) {
                mostrarAjuda();
                continue;
            }
            
            if (input.matches("(pt-en|en-pt|pt-es|es-pt|pt-fr|fr-pt)")) {
                modo = input;
                System.out.println("Modo alterado para: " + getModoDescricao(modo));
                continue;
            }
            
            if (input.isEmpty()) {
                System.out.println("Por favor, digite algum texto.");
                continue;
            }
            
            try {
                String traducao = traduzirTexto(input, modo);
                System.out.println(" Original: " + input);
                System.out.println(" Tradução: " + traducao);
                System.out.println();
            } catch (Exception e) {
                System.err.println(" Erro: " + e.getMessage());
            }
        }
        
        scanner.close();
    }
    
    private static String getModoDescricao(String modo) {
        switch (modo) {
            case "pt-en": return "Português → Inglês";
            case "en-pt": return "Inglês → Português";
            case "pt-es": return "Português → Espanhol";
            case "es-pt": return "Espanhol → Português";
            case "pt-fr": return "Português → Francês";
            case "fr-pt": return "Francês → Português";
            default: return "Português → Inglês";
        }
    }
    
    private static void mostrarAjuda() {
        System.out.println("\n=== OPÇÕES DE TRADUÇÃO ===");
        System.out.println("pt-en - Português para Inglês");
        System.out.println("en-pt - Inglês para Português");
        System.out.println("pt-es - Português para Espanhol");
        System.out.println("es-pt - Espanhol para Português");
        System.out.println("pt-fr - Português para Francês");
        System.out.println("fr-pt - Francês para Português");
        System.out.println("\nExemplo: digite 'pt-es' para mudar para português→espanhol");
        System.out.println();
    }
    
    private static String traduzirTexto(String texto, String modo) throws Exception {
        String instrucao = gerarInstrucaoTraducao(modo);
        
        String jsonBody = String.format("""
        {
          "messages": [
            {"role": "system", "content": "%s"},
            {"role": "user", "content": "%s"}
          ],
          "max_tokens": 500,
          "temperature": 0.3
        }
        """, escapeJson(instrucao), escapeJson(texto));
        
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(URL))
                .header("Content-Type", "application/json")
                .header("api-key", API_KEY)
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8))
                .build();
        
        HttpClient client = HttpClient.newHttpClient();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        
        if (response.statusCode() == 200) {
            return extrairConteudoResposta(response.body());
        } else {
            throw new RuntimeException("Erro API: " + response.statusCode() + " - " + response.body());
        }
    }
    
    private static String gerarInstrucaoTraducao(String modo) {
        switch (modo) {
            case "pt-en":
                return "You are a professional translator. Translate from Portuguese to English accurately and naturally. Respond ONLY with the translation, no explanations, no quotes.";
            case "en-pt":
                return "Você é um tradutor profissional. Traduza do inglês para português de forma precisa e natural. Responda APENAS com a tradução, sem explicações, sem aspas.";
            case "pt-es":
                return "Eres un traductor profesional. Traduce del portugués al español de manera precisa y natural. Responde SOLO con la traducción, sin explicaciones, sin comillas.";
            case "es-pt":
                return "Você é um tradutor profissional. Traduza do espanhol para português de forma precisa e natural. Responda APENAS com a tradução, sem explicações, sem aspas.";
            case "pt-fr":
                return "Vous êtes un traducteur professionnel. Traduisez du portugais vers le français avec précision et naturel. Répondez UNIQUEMENT avec la traduction, sans explications, sans guillemets.";
            case "fr-pt":
                return "Você é um tradutor profissional. Traduza do francês para português de forma precisa e natural. Responda APENAS com a tradução, sem explicações, sem aspas.";
            default:
                return "You are a professional translator. Translate accurately and naturally. Respond ONLY with the translation.";
        }
    }
    
    private static String extrairConteudoResposta(String jsonResponse) {
        try {
            int startIndex = jsonResponse.indexOf("\"content\":\"") + 11;
            int endIndex = jsonResponse.indexOf("\"", startIndex);
            
            if (startIndex > 10 && endIndex > startIndex) {
                String conteudo = jsonResponse.substring(startIndex, endIndex);
                return conteudo.replace("\\\"", "\"")
                              .replace("\\n", "\n")
                              .replace("\\t", "\t")
                              .replace("\\\\", "\\")
                              .trim();
            }
            return "Erro: Não consegui extrair a tradução da resposta.";
        } catch (Exception e) {
            return "Erro ao processar resposta: " + e.getMessage();
        }
    }
    
    private static String escapeJson(String texto) {
        return texto.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\n", "\\n")
                   .replace("\r", "\\r")
                   .replace("\t", "\\t");
    }
}