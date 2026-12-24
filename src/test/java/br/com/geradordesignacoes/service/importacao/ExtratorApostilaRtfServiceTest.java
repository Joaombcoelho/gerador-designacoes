package br.com.geradordesignacoes.service.importacao;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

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
    void extraiPartesNumeradasAteDez() throws Exception {
        String rtf = """
                {\\rtf1\\ansi
                2 a 8 de novembro (Salmo 1)
                Tesouros da Palavra de Deus
                1. Tesouros (10 min)
                Texto da parte um.
                2. Tesouros (10 min)
                Texto da parte dois.
                3. Tesouros (10 min)
                Texto da parte tres.
                Faça seu melhor no ministério
                4. Ministério (2 min)
                Iniciando conversas.
                5. Ministério (3 min)
                Fazendo discípulos.
                6. Ministério (3 min)
                Fazendo discípulos.
                Nossa vida cristã
                7. Vida cristã (5 min)
                Texto da parte sete.
                8. Vida cristã (5 min)
                Texto da parte oito.
                Faça seu melhor no ministério
                9. Ministério (3 min)
                Demonstração adicional.
                10. Ministério (4 min)
                Demonstração adicional.
                Cântico 1
                Cântico 2
                Cântico 3
                }
                """;
        Files.writeString(pastaTemporaria.resolve("mwb_2026_11.rtf"), rtf);

        var resultado = service.extrair(pastaTemporaria);

        assertEquals(1, resultado.quantidadeSemanas());
        assertTrue(resultado.json().contains("\"numero\": 10"));
        assertTrue(resultado.alertas().stream()
                .noneMatch(alerta -> alerta.contains("esperado entre 8 e 10")));
    }

    @Test
    void rejeitaCaminhoQueNaoEhPasta() {
        Path inexistente = pastaTemporaria.resolve("pasta-inexistente");

        assertThrows(IllegalArgumentException.class, () -> service.extrair(inexistente));
    }
}
