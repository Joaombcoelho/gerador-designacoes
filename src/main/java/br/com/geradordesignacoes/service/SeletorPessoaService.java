package br.com.geradordesignacoes.service;

import br.com.geradordesignacoes.model.DiagnosticoSelecaoPessoa;
import br.com.geradordesignacoes.model.Parte;
import br.com.geradordesignacoes.model.Pessoa;
import br.com.geradordesignacoes.model.ResultadoAvaliacaoPessoa;
import br.com.geradordesignacoes.model.SecaoParte;
import br.com.geradordesignacoes.model.TipoParticipacao;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class SeletorPessoaService {

    private final RegrasService regrasService;
    private final AvaliadorPessoaService avaliadorPessoaService;

    public SeletorPessoaService(
            RegrasService regrasService,
            AvaliadorPessoaService avaliadorPessoaService
    ) {
        this.regrasService = regrasService;
        this.avaliadorPessoaService = avaliadorPessoaService;
    }

    public Optional<Pessoa> selecionarMelhorPessoa(
            Parte parte,
            List<Pessoa> pessoas,
            ControleDesignacoes controle
    ) {

        return selecionarMelhorPessoa(
                parte,
                pessoas,
                controle,
                null
        );
    }

    public Optional<Pessoa> selecionarMelhorPessoa(
            Parte parte,
            List<Pessoa> pessoas,
            ControleDesignacoes controle,
            LocalDate data
    ) {

        List<ResultadoAvaliacaoPessoa> candidatos =
                avaliarPessoasElegiveis(
                        parte,
                        pessoas,
                        controle,
                        data
                );

        return candidatos.stream()
                .min(comparadorSelecao(parte, controle, data))
                .map(
                        ResultadoAvaliacaoPessoa::getPessoa
                );
    }

    public List<ResultadoAvaliacaoPessoa> avaliarCandidatos(
            Parte parte,
            List<Pessoa> pessoas,
            ControleDesignacoes controle
    ) {

        return avaliarCandidatos(
                parte,
                pessoas,
                controle,
                null
        );
    }

    public List<ResultadoAvaliacaoPessoa> avaliarCandidatos(
            Parte parte,
            List<Pessoa> pessoas,
            ControleDesignacoes controle,
            LocalDate data
    ) {

        return avaliarPessoasElegiveis(
                parte,
                pessoas,
                controle,
                data
        );
    }

    public DiagnosticoSelecaoPessoa selecionarComDiagnostico(
            Parte parte,
            List<Pessoa> pessoas,
            ControleDesignacoes controle
    ) {

        return selecionarComDiagnostico(
                parte,
                pessoas,
                controle,
                null
        );
    }

    public DiagnosticoSelecaoPessoa selecionarComDiagnostico(
            Parte parte,
            List<Pessoa> pessoas,
            ControleDesignacoes controle,
            LocalDate data
    ) {

        List<ResultadoAvaliacaoPessoa> candidatos =
                avaliarCandidatos(
                        parte,
                        pessoas,
                        controle,
                        data
                );

        ResultadoAvaliacaoPessoa escolhido =
                candidatos.stream()
                        .min(comparadorSelecao(parte, controle, data))
                        .orElse(null);

        return new DiagnosticoSelecaoPessoa(
                parte,
                candidatos,
                escolhido
        );
    }

    public DiagnosticoSelecaoPessoa selecionarComDiagnostico(
            Parte parte,
            List<Pessoa> pessoas,
            ControleDesignacoes controle,
            LocalDate data,
            TipoParticipacao tipo
    ) {
        List<ResultadoAvaliacaoPessoa> candidatos = pessoas.stream()
                .filter(pessoa -> !controle.ehPresidente(pessoa))
                .filter(pessoa -> parte.pessoaPodeExercerParticipacao(pessoa, tipo))
                .filter(pessoa -> regrasService.podeExercerParticipacao(pessoa, parte, tipo))
                .filter(pessoa -> !possuiConflitoTesourosJoias(pessoa, parte, controle, data))
                .map(pessoa -> avaliadorPessoaService.avaliar(
                        pessoa,
                        parte,
                        controle,
                        tipo
                ))
                .toList();

        ResultadoAvaliacaoPessoa escolhido = candidatos.stream()
                .min(comparadorSelecao(parte, controle, data))
                .orElse(null);

        return new DiagnosticoSelecaoPessoa(parte, candidatos, escolhido);
    }

    /**
     * Nas partes da seção Tesouros, distribui primeiro as oportunidades
     * considerando a seção inteira e, em seguida, a parte específica.
     * A pontuação tradicional (incluindo privilégio) só desempata candidatos
     * com o mesmo uso mensal, evitando concentração recorrente em uma pessoa.
     */
    private Comparator<ResultadoAvaliacaoPessoa> comparadorSelecao(
            Parte parte,
            ControleDesignacoes controle,
            LocalDate data
    ) {
        if (parte == null || controle == null || data == null
                || parte.getSecao() != SecaoParte.TESOUROS_DA_PALAVRA_DE_DEUS) {
            return Comparator.comparingInt(ResultadoAvaliacaoPessoa::getTotal)
                    .reversed();
        }

        YearMonth mes = YearMonth.from(data);
        return Comparator
                .comparingLong((ResultadoAvaliacaoPessoa resultado) ->
                        controle.quantidadeParticipacoesNaSecaoNoMes(
                                resultado.getPessoa(), parte.getSecao(), mes))
                .thenComparingLong(resultado ->
                        controle.quantidadeVezesNaParteNoMes(
                                resultado.getPessoa(), parte, mes))
                .thenComparing(Comparator.comparingInt(
                        ResultadoAvaliacaoPessoa::getTotal).reversed());
    }

    private List<ResultadoAvaliacaoPessoa> avaliarPessoasElegiveis(
            Parte parte,
            List<Pessoa> pessoas,
            ControleDesignacoes controle,
            LocalDate data
    ) {

        List<ResultadoAvaliacaoPessoa> resultados =
                new ArrayList<>();

        for (Pessoa pessoa : pessoas) {

            if (!regrasService.podeDesignar(
                    pessoa,
                    parte,
                    controle,
                    data
            )) {
                continue;
            }

            if (possuiConflitoTesourosJoias(
                    pessoa,
                    parte,
                    controle,
                    data
            )) {
                continue;
            }

            resultados.add(
                    avaliadorPessoaService.avaliar(
                            pessoa,
                            parte,
                            controle
                    )
            );
        }

        return resultados;
    }

    /**
     * Verifica se a pessoa já recebeu, na mesma semana,
     * a parte que entra em conflito com a parte atual.
     * A regra é:
     * DISCURSO_TESOUROS
     *      ↕
     * JOIAS_ESPIRITUAIS
     * O bloqueio ocorre somente quando a data é a mesma.
     */
    private boolean possuiConflitoTesourosJoias(
            Pessoa pessoa,
            Parte parte,
            ControleDesignacoes controle,
            LocalDate data
    ) {
        if (data == null) {
            return false;
        }

        return controle.possuiConflitoTesourosJoias(
                pessoa,
                parte,
                data
        );
    }
}