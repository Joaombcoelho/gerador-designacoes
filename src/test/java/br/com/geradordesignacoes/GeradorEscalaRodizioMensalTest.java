package br.com.geradordesignacoes;

import br.com.geradordesignacoes.model.*;
import br.com.geradordesignacoes.service.GeradorEscala;
import br.com.geradordesignacoes.service.RegrasService;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class GeradorEscalaRodizioMensalTest {

    @Test
    void deveEsgotarListaDeResponsaveisEAjudantesAntesDeRepetirNoMes() {
        GeradorEscala gerador = new GeradorEscala(new RegrasService());
        List<Pessoa> pessoas = criarPessoas(8);
        List<Parte> partes = List.of(
                criarDemonstracao("Demonstração 1"),
                criarDemonstracao("Demonstração 2")
        );
        List<ParticipacaoDesignacao> historico = new ArrayList<>();

        for (int semana = 1; semana <= 4; semana++) {
            LocalDate data = LocalDate.of(2026, 8, 5).plusWeeks(semana - 1);
            ResultadoGeracaoEscala resultado = gerador.gerarSemPersistir(
                    data,
                    partes,
                    pessoas,
                    new HistoricoDesignacoes(historico)
            );

            assertFalse(resultado.possuiErros(), resultado.erros().toString());
            historico.addAll(resultado.participacoes().stream()
                    .filter(participacao -> participacao.data().equals(data))
                    .toList());
        }

        Map<Pessoa, Long> responsaveisPorPessoa = historico.stream()
                .filter(p -> p.parte().getTipo() == TipoParte.DEMONSTRACAO)
                .filter(p -> p.tipoParticipacao() == TipoParticipacao.RESPONSAVEL)
                .collect(Collectors.groupingBy(ParticipacaoDesignacao::pessoa, Collectors.counting()));

        Map<Pessoa, Long> ajudantesPorPessoa = historico.stream()
                .filter(p -> p.parte().getTipo() == TipoParte.DEMONSTRACAO)
                .filter(p -> p.tipoParticipacao() == TipoParticipacao.AJUDANTE)
                .collect(Collectors.groupingBy(ParticipacaoDesignacao::pessoa, Collectors.counting()));

        assertEquals(8, responsaveisPorPessoa.size());
        assertEquals(8, ajudantesPorPessoa.size());
        assertEquals(1L, responsaveisPorPessoa.values().stream().distinct().findFirst().orElseThrow());
        assertEquals(1L, ajudantesPorPessoa.values().stream().distinct().findFirst().orElseThrow());
        assertEquals(8L, responsaveisPorPessoa.values().stream().mapToLong(Long::longValue).sum());
        assertEquals(8L, ajudantesPorPessoa.values().stream().mapToLong(Long::longValue).sum());
    }

    private List<Pessoa> criarPessoas(int quantidade) {
        List<Pessoa> pessoas = new ArrayList<>();
        for (int i = 1; i <= quantidade; i++) {
            pessoas.add(new Pessoa(
                    "Participante " + i,
                    Sexo.MASCULINO,
                    true,
                    true,
                    true,
                    false,
                    false,
                    false,
                    false,
                    false,
                    Privilegio.SERVO_MINISTERIAL,
                    NivelLeitura.BASICO
            ));
        }
        return pessoas;
    }

    private Parte criarDemonstracao(String nome) {
        return new Parte(
                nome,
                TipoParte.DEMONSTRACAO,
                Privilegio.SERVO_MINISTERIAL,
                true,
                SexoPermitido.MASCULINO,
                2,
                false,
                List.of(TipoParticipacao.RESPONSAVEL, TipoParticipacao.AJUDANTE)
        );
    }
}
