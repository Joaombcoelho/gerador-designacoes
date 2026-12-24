package br.com.geradordesignacoes.service.importacao;

import br.com.geradordesignacoes.model.SecaoParte;
import br.com.geradordesignacoes.model.Parte;
import br.com.geradordesignacoes.model.Privilegio;
import br.com.geradordesignacoes.model.SexoPermitido;
import br.com.geradordesignacoes.model.NivelLeitura;
import br.com.geradordesignacoes.model.TipoParticipacao;
import br.com.geradordesignacoes.model.TipoVariacaoParte;
import java.util.List;
import br.com.geradordesignacoes.model.TipoParte;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class MapeadorParteApostilaServiceTest {

    private final MapeadorParteApostilaService service =
            new MapeadorParteApostilaService();

    @Test
    void deveReconhecerTipoPeloSubtituloSemDependerDeAcentos() {
        var parte = parte("Iniciando conversas", null);

        assertEquals(TipoParte.INICIANDO_CONVERSAS, service.inferirTipo(parte));
    }

    @Test
    void deveReconhecerTipoPelaDescricaoQuandoSubtituloNaoExiste() {
        var parte = parte(null, "Demonstração: Cultivando interesse.");

        assertEquals(TipoParte.CULTIVANDO_INTERESSE, service.inferirTipo(parte));
    }

    @Test
    void deveReconhecerTipoPeloTemaQuandoSubtituloEDescricaoNaoExistem() {
        assertEquals(TipoParte.JOIAS_ESPIRITUAIS,
                service.inferirTipo(parte(2, "Joias espirituais", SecaoParte.TESOUROS_DA_PALAVRA_DE_DEUS, null, null)));
        assertEquals(TipoParte.LEITURA,
                service.inferirTipo(parte(3, "Leitura da Bíblia", SecaoParte.TESOUROS_DA_PALAVRA_DE_DEUS, null, null)));
    }

    @Test
    void deveReconhecerPartesNumeradasEEstudoBiblicoNaUltimaSecao() {
        assertEquals(TipoParte.DISCURSO,
                service.inferirTipo(parte(7, "Nunca se Esqueça do Que Jeová se Lembra",
                        SecaoParte.NOSSA_VIDA_CRISTA, null, null)));
        assertEquals(TipoParte.DIRIGENTE_ESTUDO,
                service.inferirTipo(parte(8, "Estudo bíblico de congregação",
                        SecaoParte.NOSSA_VIDA_CRISTA, null, null)));
    }

    @Test
    void deveReconhecerNecessidadesLocaisMesmoQuandoOcupaAPosicaoSete() {
        var parteApostila = parte(7, "Necessidades locais",
                SecaoParte.NOSSA_VIDA_CRISTA, null, null);

        assertEquals(TipoParte.NECESSIDADES_LOCAIS, service.inferirTipo(parteApostila));

        Parte necessidadesLocais = parteCatalogo(
                "Necessidades locais", TipoParte.NECESSIDADES_LOCAIS, 21);
        Parte discurso = parteCatalogo("Parte 1", TipoParte.DISCURSO, 18);
        var resultado = service.mapear(parteApostila, List.of(necessidadesLocais, discurso));

        assertEquals(MapeadorParteApostilaService.SituacaoMapeamento.CORRESPONDENCIA_UNICA,
                resultado.situacao());
        assertEquals(List.of("Necessidades locais"),
                resultado.candidatos().stream().map(Parte::getNome).toList());
    }

    @Test
    void deveDeixarTipoSemInferenciaQuandoTextoNaoForConhecido() {
        var parte = parte("Discurso", "Considere como aplicar o texto bíblico.");

        assertNull(service.inferirTipo(parte));
    }


    @Test
    void deveManterCompatibilidadeComCatalogoDeDiscursosLegadosSemEscolherArbitrariamente() {
        List<Parte> catalogo = List.of(
                parteCatalogo("Parte 1", TipoParte.PARTE_1, 18),
                parteCatalogo("Parte 2", TipoParte.PARTE_2, 19),
                parteCatalogo("Parte 3", TipoParte.PARTE_3, 20));

        var resultado = service.mapear(
                parte(7, "Nunca se Esqueça do Que Jeová se Lembra",
                        SecaoParte.NOSSA_VIDA_CRISTA, null, null),
                catalogo);

        assertEquals(TipoParte.DISCURSO, resultado.tipoInferido());
        assertEquals(MapeadorParteApostilaService.SituacaoMapeamento.AMBIGUO,
                resultado.situacao());
        assertEquals(3, resultado.candidatos().size());
    }

    @Test
    void deveExigirConferenciaManualParaOcorrenciasDeFazendoDiscipulos() {
        Parte parteDoPresidente = new Parte(
                "Fazendo discípulos_Ancião", TipoParte.FAZENDO_DISCIPULOS,
                Privilegio.ANCIAO, false, SexoPermitido.MASCULINO,
                1, false, NivelLeitura.BASICO, SecaoParte.MINISTERIO,
                null, false, 4, List.of(TipoParticipacao.PRESIDENTE));
        Parte parteRegular = new Parte(
                "Fazendo discípulos", TipoParte.FAZENDO_DISCIPULOS,
                Privilegio.PUBLICADOR, false, SexoPermitido.AMBOS,
                1, false, NivelLeitura.BASICO, SecaoParte.MINISTERIO,
                null, false, 5, List.of(TipoParticipacao.ORADOR));

        var parteApostila = parte(4, "Fazendo discípulos",
                SecaoParte.MINISTERIO, "Discurso", "Resumo de uma lição.");
        var resultado = service.mapear(
                parteApostila, List.of(parteDoPresidente, parteRegular));

        assertNull(resultado.tipoInferido());
        assertEquals(MapeadorParteApostilaService.SituacaoMapeamento.REQUER_CONFERENCIA,
                resultado.situacao());
        assertEquals(List.of("Fazendo discípulos_Ancião", "Fazendo discípulos"),
                resultado.candidatos().stream().map(Parte::getNome).toList());
        assertEquals(false, resultado.possuiCorrespondenciaUnica());
    }

    @Test
    void deveOferecerCandidatosDaSecaoQuandoTipoDeMinisterioNaoTemCorrespondenciaExata() {
        Parte demonstracao = new Parte(
                31, "Demonstração", TipoParte.DEMONSTRACAO, Privilegio.PUBLICADOR,
                false, SexoPermitido.AMBOS, 1, false, NivelLeitura.BASICO,
                SecaoParte.MINISTERIO, TipoVariacaoParte.VARIAVEL, true, 4, List.of());
        var parteApostila = parte(4, "Tema da designação",
                SecaoParte.MINISTERIO, "Iniciando conversas", "Demonstração.");

        var resultado = service.mapear(parteApostila, List.of(demonstracao));

        assertNull(resultado.tipoInferido());
        assertEquals(MapeadorParteApostilaService.SituacaoMapeamento.REQUER_CONFERENCIA,
                resultado.situacao());
        assertEquals(List.of(demonstracao), resultado.candidatos());
    }

    private static Parte parteCatalogo(String nome, TipoParte tipo, int ordem) {
        return new Parte(
                nome, tipo, Privilegio.PUBLICADOR, false, SexoPermitido.AMBOS,
                1, false, NivelLeitura.BASICO, SecaoParte.NOSSA_VIDA_CRISTA,
                null, false, ordem, List.of(TipoParticipacao.ORADOR));
    }

    private static ImportacaoApostilaJsonService.ParteApostila parte(
            String subtitulo,
            String descricao
    ) {
        return parte(4, "Tema de teste", SecaoParte.MINISTERIO, subtitulo, descricao);
    }

    private static ImportacaoApostilaJsonService.ParteApostila parte(
            int numero,
            String tema,
            SecaoParte secao,
            String subtitulo,
            String descricao
    ) {
        return new ImportacaoApostilaJsonService.ParteApostila(
                numero, tema, 5, secao, "Seção de teste", subtitulo, descricao
        );
    }
}
