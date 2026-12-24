package br.com.geradordesignacoes;

import br.com.geradordesignacoes.model.*;
import br.com.geradordesignacoes.service.RegrasService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class RegrasServiceTest {

    private RegrasService regrasService;

    @BeforeEach
    void setUp() {
        regrasService = new RegrasService();
    }

    @Test
    void devePermitirLeitura() {

        Pessoa pessoa = new Pessoa(
                "Leitor",
                Sexo.MASCULINO,
                true,
                true,
                true,
                true,
                false,
                Privilegio.BATIZADO
        );

        Parte parte = new Parte(
                "Leitura",
                TipoParte.LEITURA,
                Privilegio.BATIZADO,
                false,
                SexoPermitido.AMBOS,
                1,
                false,
                List.of(TipoParticipacao.LEITOR)
        );

        assertTrue(
                regrasService.podeDesignar(
                        pessoa,
                        parte,
                        new ArrayList<>()
                )
        );
    }

    @Test
    void naoDevePermitirPessoaInativa() {

        Pessoa pessoa = new Pessoa(
                "Inativo",
                Sexo.MASCULINO,
                false,
                true,
                true,
                true,
                false,
                Privilegio.BATIZADO
        );

        Parte parte = new Parte(
                "Leitura",
                TipoParte.LEITURA,
                Privilegio.BATIZADO,
                false,
                SexoPermitido.AMBOS,
                1,
                false,
                List.of(TipoParticipacao.LEITOR)
        );

        assertFalse(
                regrasService.podeDesignar(
                        pessoa,
                        parte,
                        new ArrayList<>()
                )
        );
    }

    @Test
    void naoDevePermitirPessoaJaDesignada() {

        Pessoa pessoa = new Pessoa(
                "João",
                Sexo.MASCULINO,
                true,
                true,
                true,
                true,
                false,
                Privilegio.BATIZADO
        );

        Parte parte = new Parte(
                "Leitura",
                TipoParte.LEITURA,
                Privilegio.BATIZADO,
                false,
                SexoPermitido.AMBOS,
                1,
                false,
                List.of(TipoParticipacao.LEITOR)
        );

        List<Pessoa> jaDesignadas = new ArrayList<>();

        jaDesignadas.add(pessoa);

        assertFalse(
                regrasService.podeDesignar(
                        pessoa,
                        parte,
                        jaDesignadas
                )
        );
    }

    @Test
    void devePermitirFormarDemonstracao() {

        Pessoa responsavel = new Pessoa(
                "Responsável",
                Sexo.MASCULINO,
                true,
                true,
                true,
                true,
                false,
                Privilegio.BATIZADO
        );

        Pessoa ajudante = new Pessoa(
                "Ajudante",
                Sexo.MASCULINO,
                true,
                false,
                true,
                false,
                false,
                Privilegio.PUBLICADOR
        );

        assertTrue(
                regrasService.podeFormarDemonstracao(
                        responsavel,
                        ajudante,
                        new ArrayList<>()
                )
        );
    }

    @Test
    void naoDevePermitirDemonstracaoComSexoDiferente() {

        Pessoa responsavel = new Pessoa(
                "Responsável",
                Sexo.MASCULINO,
                true,
                true,
                true,
                true,
                false,
                Privilegio.BATIZADO
        );

        Pessoa ajudante = new Pessoa(
                "Ajudante",
                Sexo.FEMININO,
                true,
                false,
                true,
                false,
                false,
                Privilegio.PUBLICADOR
        );

        assertFalse(
                regrasService.podeFormarDemonstracao(
                        responsavel,
                        ajudante,
                        new ArrayList<>()
                )
        );
    }

    @Test
    void naoDevePermitirMesmoParticipante() {

        Pessoa pessoa = new Pessoa(
                "Mesmo",
                Sexo.MASCULINO,
                true,
                true,
                true,
                true,
                false,
                Privilegio.BATIZADO
        );

        assertFalse(
                regrasService.podeFormarDemonstracao(
                        pessoa,
                        pessoa,
                        new ArrayList<>()
                )
        );
    }

    @Test
    void devePermitirDemonstracaoComParte() {

        Pessoa responsavel = new Pessoa(
                "Responsável",
                Sexo.MASCULINO,
                true,
                true,
                true,
                true,
                false,
                Privilegio.BATIZADO
        );

        Pessoa ajudante = new Pessoa(
                "Ajudante",
                Sexo.MASCULINO,
                true,
                false,
                true,
                false,
                false,
                Privilegio.PUBLICADOR
        );

        Parte parte = new Parte(
                "Demonstração",
                TipoParte.DEMONSTRACAO,
                Privilegio.PUBLICADOR,
                true,
                SexoPermitido.AMBOS,
                2,
                false,
                List.of(
                        TipoParticipacao.RESPONSAVEL,
                        TipoParticipacao.AJUDANTE
                )
        );

        assertTrue(
                regrasService.podeFormarDemonstracao(
                        parte,
                        responsavel,
                        ajudante,
                        new ArrayList<>()
                )
        );
    }

    @Test
    void devePermitirServoReceberDesignacoesEmSecoesDiferentesNaReuniao() {
        Pessoa servo = new Pessoa(
                "Servo", Sexo.MASCULINO, true,
                true, true, true, true,
                Privilegio.SERVO_MINISTERIAL
        );
        Parte tesouros = parteComSecao(
                "Leitura", TipoParte.LEITURA,
                SecaoParte.TESOUROS_DA_PALAVRA_DE_DEUS, TipoParticipacao.LEITOR);
        Parte vidaCrista = parteComSecao(
                "Discurso", TipoParte.DISCURSO,
                SecaoParte.NOSSA_VIDA_CRISTA);
        java.time.LocalDate data = java.time.LocalDate.of(2026, 12, 2);
        br.com.geradordesignacoes.service.ControleDesignacoes controle =
                new br.com.geradordesignacoes.service.ControleDesignacoes();
        controle.registrarParticipacao(new ParticipacaoDesignacao(
                data, servo, tesouros, TipoParticipacao.LEITOR));

        assertTrue(regrasService.podeDesignar(servo, vidaCrista, controle, data));
    }

    private static Parte parteComSecao(
            String nome,
            TipoParte tipo,
            SecaoParte secao
    ) {
        return parteComSecao(nome, tipo, secao, TipoParticipacao.ORADOR);
    }

    private static Parte parteComSecao(
            String nome,
            TipoParte tipo,
            SecaoParte secao,
            TipoParticipacao participacao
    ) {
        return new Parte(
                nome, tipo, Privilegio.PUBLICADOR,
                false, SexoPermitido.AMBOS, 1, false,
                NivelLeitura.BASICO, secao, null, false, 1,
                List.of(participacao)
        );
    }

    @Test
    void naoDevePermitirAnciaoReceberDuasPartesDaMesmaSecaoNaReuniao() {
        Pessoa anciao = new Pessoa(
                "Ancião", Sexo.MASCULINO, true,
                true, true, true, true,
                Privilegio.ANCIAO
        );
        Parte leitura = parteComSecao(
                "Leitura", TipoParte.LEITURA,
                SecaoParte.TESOUROS_DA_PALAVRA_DE_DEUS, TipoParticipacao.LEITOR);
        Parte joias = parteComSecao(
                "Joias", TipoParte.JOIAS_ESPIRITUAIS,
                SecaoParte.TESOUROS_DA_PALAVRA_DE_DEUS);
        java.time.LocalDate data = java.time.LocalDate.of(2026, 12, 2);
        br.com.geradordesignacoes.service.ControleDesignacoes controle =
                new br.com.geradordesignacoes.service.ControleDesignacoes();
        controle.registrarParticipacao(new ParticipacaoDesignacao(
                data, anciao, leitura, TipoParticipacao.LEITOR));

        assertFalse(regrasService.podeDesignar(anciao, joias, controle, data));
    }



    @Test
    void historicoDaDataRegeneradaNaoDeveBloquearNovaDesignacaoNaMesmaSecao() {
        Pessoa anciao = new Pessoa(
                "Ancião", Sexo.MASCULINO, true,
                true, true, true, true,
                Privilegio.ANCIAO
        );
        Parte leitura = parteComSecao(
                "Leitura", TipoParte.LEITURA,
                SecaoParte.TESOUROS_DA_PALAVRA_DE_DEUS, TipoParticipacao.LEITOR);
        Parte joias = parteComSecao(
                "Joias", TipoParte.JOIAS_ESPIRITUAIS,
                SecaoParte.TESOUROS_DA_PALAVRA_DE_DEUS);
        java.time.LocalDate data = java.time.LocalDate.of(2026, 12, 2);
        br.com.geradordesignacoes.service.ControleDesignacoes controle =
                new br.com.geradordesignacoes.service.ControleDesignacoes(
                        new HistoricoDesignacoes(List.of(
                                new ParticipacaoDesignacao(
                                        data, anciao, leitura, TipoParticipacao.LEITOR)
                        ))
                );

        assertTrue(regrasService.podeDesignar(anciao, joias, controle, data));
    }


    @Test
    void devePermitirPresidenteReceberParteQueExigeExplicitamenteParticipacaoPresidente() {
        Pessoa presidente = new Pessoa(
                "Presidente", Sexo.MASCULINO, true,
                true, true, true, true, true,
                true, false, Privilegio.ANCIAO, NivelLeitura.BASICO
        );
        java.time.LocalDate data = java.time.LocalDate.of(2027, 1, 25);
        Parte presidencia = new Parte(
                "Presidência", TipoParte.PRESIDENTE_REUNIAO,
                Privilegio.ANCIAO, false, SexoPermitido.MASCULINO,
                1, false, List.of(TipoParticipacao.PRESIDENTE)
        );
        Parte fazendoDiscipulosAnciao = new Parte(
                "Fazendo discípulos_Ancião", TipoParte.FAZENDO_DISCIPULOS,
                Privilegio.ANCIAO, false, SexoPermitido.MASCULINO,
                1, false, NivelLeitura.BASICO,
                SecaoParte.MINISTERIO, null, false, 4,
                List.of(TipoParticipacao.PRESIDENTE)
        );
        br.com.geradordesignacoes.service.ControleDesignacoes controle =
                new br.com.geradordesignacoes.service.ControleDesignacoes();
        controle.definirPresidente(presidente);
        controle.registrarParticipacao(new ParticipacaoDesignacao(
                data, presidente, presidencia, TipoParticipacao.PRESIDENTE
        ));

        assertTrue(regrasService.podeDesignar(
                presidente, fazendoDiscipulosAnciao, controle, data
        ));
    }

    @Test
    void naoDevePermitirPresidenteReceberParteComumMesmoSendoAnciao() {
        Pessoa presidente = new Pessoa(
                "Presidente", Sexo.MASCULINO, true,
                true, true, true, true, true,
                true, false, Privilegio.ANCIAO, NivelLeitura.BASICO
        );
        java.time.LocalDate data = java.time.LocalDate.of(2027, 1, 25);
        Parte presidencia = new Parte(
                "Presidência", TipoParte.PRESIDENTE_REUNIAO,
                Privilegio.ANCIAO, false, SexoPermitido.MASCULINO,
                1, false, List.of(TipoParticipacao.PRESIDENTE)
        );
        Parte fazendoDiscipulosComum = new Parte(
                "Fazendo discípulos", TipoParte.FAZENDO_DISCIPULOS,
                Privilegio.ANCIAO, false, SexoPermitido.MASCULINO,
                1, false, List.of(TipoParticipacao.ORADOR)
        );
        br.com.geradordesignacoes.service.ControleDesignacoes controle =
                new br.com.geradordesignacoes.service.ControleDesignacoes();
        controle.definirPresidente(presidente);
        controle.registrarParticipacao(new ParticipacaoDesignacao(
                data, presidente, presidencia, TipoParticipacao.PRESIDENTE
        ));

        assertFalse(regrasService.podeDesignar(
                presidente, fazendoDiscipulosComum, controle, data
        ));
    }

}
