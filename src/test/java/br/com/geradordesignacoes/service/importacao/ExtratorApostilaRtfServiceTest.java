package br.com.geradordesignacoes.service.importacao;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExtratorApostilaRtfServiceTest {

    private final ExtratorApostilaRtfService service = new ExtratorApostilaRtfService();

    @TempDir
    Path pastaTemporaria;

    @Test
    void rejeitaPastaSemArquivosRtf() {
        IllegalArgumentException erro = assertThrows(
                IllegalArgumentException.class,
                () -> service.extrair(pastaTemporaria)
        );

        assertTrue(erro.getMessage().contains("Nenhum arquivo .rtf"));
    }

    @Test
    void rejeitaCaminhoQueNaoEhPasta() {
        Path inexistente = pastaTemporaria.resolve("pasta-inexistente");

        assertThrows(IllegalArgumentException.class, () -> service.extrair(inexistente));
    }

    @Test
    void identificaCultivandoInteresseMesmoQuandoHaInstrucaoAntesDoSubtitulo() throws IOException {
        String[] linhas = {
                "1 a 7 de dezembro (Salmo 1)",
                "Tesouros da Palavra de Deus",
                "1. Tema um (5 min)",
                "2. Tema dois (5 min)",
                "3. Tema três (5 min)",
                "Fa\\'e7a seu melhor no minist\\'e9rio",
                "4. Faça revisitas (5 min)",
                "Demonstração: considere uma situação prática.",
                "Cultivando interesse.",
                "5. Outra modalidade (5 min)",
                "Iniciando conversas.",
                "6. Mais uma modalidade (5 min)",
                "Fazendo discípulos.",
                "Nossa vida crist\\'e3",
                "7. Tema sete (5 min)",
                "Discurso.",
                "8. Estudo bíblico (5 min)",
                "Estudo bíblico.",
                "9. Parte adicional (5 min)",
                "10. Outra parte adicional (5 min)",
                "Cantico 1",
                "Cantico 2",
                "Cantico 3"
        };
        String rtf = "{\\rtf1 " + String.join("\\par\n", linhas) + "}";
        Files.writeString(pastaTemporaria.resolve("apostila-2026.rtf"), rtf);

        var resultado = service.extrair(pastaTemporaria);

        assertTrue(resultado.json().contains("\"subtitulo\": \"Cultivando interesse\""),
                resultado.json());
        assertTrue(resultado.json().contains("\"numero\": 9"), resultado.json());
        assertTrue(resultado.json().contains("\"numero\": 10"), resultado.json());
    }

}
