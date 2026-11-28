package br.com.geradordesignacoes;

import br.com.geradordesignacoes.model.*;
import br.com.geradordesignacoes.service.ControleDesignacoes;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ControleDesignacoesTest {

    @Test
    void deveRegistrarPessoa() {

        ControleDesignacoes controle =
                new ControleDesignacoes();

        Pessoa pessoa = criarPessoa();

        controle.registrar(pessoa);

        assertEquals(
                1,
                controle.getPessoasDesignadas().size()
        );
    }

    @Test
    void deveIncrementarQuantidadeDaPessoa() {

        ControleDesignacoes controle =
                new ControleDesignacoes();

        Pessoa pessoa = criarPessoa();

        controle.registrar(pessoa);
        controle.registrar(pessoa);

        assertEquals(
                2,
                controle.quantidadeDe(pessoa)
        );
    }

    @Test
    void naoDeveDuplicarPessoaNaListaDeDesignadas() {

        ControleDesignacoes controle =
                new ControleDesignacoes();

        Pessoa pessoa = criarPessoa();

        controle.registrar(pessoa);
        controle.registrar(pessoa);
        controle.registrar(pessoa);

        assertEquals(
                1,
                controle.getPessoasDesignadas().size()
        );
    }

    @Test
    void deveRegistrarParticipacao() {

        ControleDesignacoes controle =
                new ControleDesignacoes();

        Pessoa pessoa = criarPessoa();

        Parte parte = criarParte();

        ParticipacaoDesignacao participacao =
                new ParticipacaoDesignacao(
                        LocalDate.now(),
                        pessoa,
                        parte,
                        TipoParticipacao.LEITOR
                );

        controle.registrarParticipacao(participacao);

        assertEquals(
                1,
                controle.getParticipacoes().size()
        );
    }

    @Test
    void deveRetornarParticipacoes() {

        ControleDesignacoes controle =
                new ControleDesignacoes();

        ParticipacaoDesignacao participacao =
                new ParticipacaoDesignacao(
                        LocalDate.now(),
                        criarPessoa(),
                        criarParte(),
                        TipoParticipacao.LEITOR
                );

        controle.registrarParticipacao(participacao);

        assertFalse(
                controle.getParticipacoes().isEmpty()
        );
    }

    @Test
    void deveInformarQuantidadeDeParticipacoes() {

        ControleDesignacoes controle =
                new ControleDesignacoes();

        Pessoa pessoa = criarPessoa();

        controle.registrar(pessoa);
        controle.registrar(pessoa);

        assertEquals(
                2,
                controle.quantidadeDe(pessoa)
        );
    }

    @Test
    void deveInformarQuePessoaJaFezParte() {

        ControleDesignacoes controle =
                new ControleDesignacoes();

        Pessoa pessoa = criarPessoa();

        Parte parte = criarParte();

        controle.registrarParticipacao(
                new ParticipacaoDesignacao(
                        LocalDate.now(),
                        pessoa,
                        parte,
                        TipoParticipacao.LEITOR
                )
        );

        assertTrue(
                controle.jaFezParte(
                        pessoa,
                        parte
                )
        );
    }

    @Test
    void deveRetornarQuantidadeVezesNaParte() {

        ControleDesignacoes controle =
                new ControleDesignacoes();

        Pessoa pessoa = criarPessoa();

        Parte parte = criarParte();

        controle.registrarParticipacao(
                new ParticipacaoDesignacao(
                        LocalDate.now(),
                        pessoa,
                        parte,
                        TipoParticipacao.LEITOR
                )
        );

        controle.registrarParticipacao(
                new ParticipacaoDesignacao(
                        LocalDate.now(),
                        pessoa,
                        parte,
                        TipoParticipacao.LEITOR
                )
        );

        assertEquals(
                2,
                controle.quantidadeVezesNaParte(
                        pessoa,
                        parte
                )
        );
    }

    @Test
    void deveInicializarComHistorico() {

        Pessoa pessoa = criarPessoa();

        Parte parte = criarParte();

        HistoricoDesignacoes historico =
                new HistoricoDesignacoes();

        historico.adicionar(
                new ParticipacaoDesignacao(
                        LocalDate.now(),
                        pessoa,
                        parte,
                        TipoParticipacao.LEITOR
                )
        );

        ControleDesignacoes controle =
                new ControleDesignacoes(
                        historico
                );

        assertEquals(
                1,
                controle.quantidadeDe(pessoa)
        );

        assertTrue(
                controle.getPessoasDesignadas().isEmpty()
        );
    }

    @Test
    void deveInicializarComListaDeParticipacoes() {

        Pessoa pessoa = criarPessoa();

        Parte parte = criarParte();

        ParticipacaoDesignacao participacao =
                new ParticipacaoDesignacao(
                        LocalDate.now(),
                        pessoa,
                        parte,
                        TipoParticipacao.LEITOR
                );

        ControleDesignacoes controle =
                new ControleDesignacoes(
                        List.of(participacao)
                );

        assertEquals(
                1,
                controle.quantidadeDe(pessoa)
        );

        assertEquals(
                1,
                controle.getParticipacoes().size()
        );
    }

    @Test
    void deveContarPapelNoMesIndependentementeDaParte() {
        Pessoa pessoa = criarPessoa();
        Parte primeiraParte = criarParte();
        Parte segundaParte = new Parte(
                "Demonstração 2", TipoParte.DEMONSTRACAO,
                Privilegio.SERVO_MINISTERIAL, true, SexoPermitido.MASCULINO,
                2, false, List.of(TipoParticipacao.RESPONSAVEL, TipoParticipacao.AJUDANTE));
        HistoricoDesignacoes historico = new HistoricoDesignacoes(List.of(
                new ParticipacaoDesignacao(LocalDate.of(2026, 11, 3), pessoa,
                        primeiraParte, TipoParticipacao.RESPONSAVEL),
                new ParticipacaoDesignacao(LocalDate.of(2026, 11, 10), pessoa,
                        segundaParte, TipoParticipacao.RESPONSAVEL),
                new ParticipacaoDesignacao(LocalDate.of(2026, 10, 27), pessoa,
                        primeiraParte, TipoParticipacao.RESPONSAVEL),
                new ParticipacaoDesignacao(LocalDate.of(2026, 11, 17), pessoa,
                        primeiraParte, TipoParticipacao.AJUDANTE)));
        ControleDesignacoes controle = new ControleDesignacoes(historico);

        assertEquals(2, controle.quantidadeVezesNoMes(
                pessoa, TipoParticipacao.RESPONSAVEL, java.time.YearMonth.of(2026, 11)));
        assertEquals(1, controle.quantidadeVezesNoMes(
                pessoa, TipoParticipacao.AJUDANTE, java.time.YearMonth.of(2026, 11)));
        assertEquals(0, controle.quantidadeVezesNoMes(
                pessoa, TipoParticipacao.RESPONSAVEL, java.time.YearMonth.of(2026, 12)));
    }

    @Test
    void deveContarRepeticaoDaMesmaDuplaNoMes() {
        Pessoa responsavel = criarPessoa();
        Pessoa ajudante = new Pessoa(
                "Ajudante Teste", Sexo.MASCULINO, true, true, true,
                true, false, Privilegio.PUBLICADOR);
        Parte parte = new Parte(
                "Demonstração", TipoParte.DEMONSTRACAO,
                Privilegio.SERVO_MINISTERIAL, true, SexoPermitido.MASCULINO,
                2, false, List.of(TipoParticipacao.RESPONSAVEL, TipoParticipacao.AJUDANTE));
        HistoricoDesignacoes historico = new HistoricoDesignacoes(List.of(
                new ParticipacaoDesignacao(LocalDate.of(2026, 11, 3), responsavel,
                        parte, TipoParticipacao.RESPONSAVEL),
                new ParticipacaoDesignacao(LocalDate.of(2026, 11, 3), ajudante,
                        parte, TipoParticipacao.AJUDANTE),
                new ParticipacaoDesignacao(LocalDate.of(2026, 11, 10), responsavel,
                        parte, TipoParticipacao.RESPONSAVEL),
                new ParticipacaoDesignacao(LocalDate.of(2026, 11, 10), ajudante,
                        parte, TipoParticipacao.AJUDANTE)));
        ControleDesignacoes controle = new ControleDesignacoes(historico);

        assertEquals(2, controle.quantidadeVezesDuplaNoMes(
                responsavel, ajudante, java.time.YearMonth.of(2026, 11)));
        assertEquals(0, controle.quantidadeVezesDuplaNoMes(
                ajudante, responsavel, java.time.YearMonth.of(2026, 11)));
    }

    @Test
    void naoDeveAssociarResponsavelEAjudanteDeSalasDiferentesComoDupla() {
        Pessoa responsavel = criarPessoa();
        Pessoa ajudante = new Pessoa(
                "Ajudante Teste", Sexo.MASCULINO, true, true, true,
                true, false, Privilegio.PUBLICADOR);
        Parte parte = new Parte(
                "Demonstração", TipoParte.DEMONSTRACAO,
                Privilegio.SERVO_MINISTERIAL, true, SexoPermitido.MASCULINO,
                2, false, List.of(TipoParticipacao.RESPONSAVEL, TipoParticipacao.AJUDANTE));
        HistoricoDesignacoes historico = new HistoricoDesignacoes(List.of(
                new ParticipacaoDesignacao(LocalDate.of(2026, 11, 3), responsavel,
                        parte, TipoParticipacao.RESPONSAVEL, SalaDesignacao.PRINCIPAL),
                new ParticipacaoDesignacao(LocalDate.of(2026, 11, 3), ajudante,
                        parte, TipoParticipacao.AJUDANTE, SalaDesignacao.B)));
        ControleDesignacoes controle = new ControleDesignacoes(historico);

        assertEquals(0, controle.quantidadeVezesDuplaNoMes(
                responsavel, ajudante, java.time.YearMonth.of(2026, 11)));
    }

    @Test
    void deveContarResponsavelEAjudanteComoUmaUnicaRodadaMensalGlobal() {
        Pessoa pessoa = criarPessoa();
        Parte parte = criarParte();
        HistoricoDesignacoes historico = new HistoricoDesignacoes(List.of(
                new ParticipacaoDesignacao(LocalDate.of(2026, 12, 2), pessoa,
                        parte, TipoParticipacao.RESPONSAVEL, SalaDesignacao.PRINCIPAL),
                new ParticipacaoDesignacao(LocalDate.of(2026, 12, 9), pessoa,
                        parte, TipoParticipacao.AJUDANTE, SalaDesignacao.B)
        ));
        ControleDesignacoes controle = new ControleDesignacoes(historico);

        assertEquals(2, controle.quantidadeParticipacoesDemonstracaoNoMes(
                pessoa, java.time.YearMonth.of(2026, 12)));
        assertEquals(0, controle.quantidadeParticipacoesDemonstracaoNoMes(
                pessoa, java.time.YearMonth.of(2027, 1)));
    }

    private Pessoa criarPessoa() {

        return new Pessoa(
                "Pessoa Teste",
                Sexo.MASCULINO,
                true,
                true,
                true,
                true,
                false,
                Privilegio.PUBLICADOR
        );
    }

    private Parte criarParte() {

        return new Parte(
                "Parte Teste",
                TipoParte.LEITURA,
                Privilegio.PUBLICADOR,
                false,
                SexoPermitido.AMBOS,
                1,
                false,
                List.of(
                        TipoParticipacao.LEITOR
                )
        );
    }
}