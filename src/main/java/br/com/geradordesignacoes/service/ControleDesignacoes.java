package br.com.geradordesignacoes.service;

import br.com.geradordesignacoes.model.HistoricoDesignacoes;
import br.com.geradordesignacoes.model.Parte;
import br.com.geradordesignacoes.model.ParticipacaoDesignacao;
import br.com.geradordesignacoes.model.Pessoa;
import br.com.geradordesignacoes.model.SecaoParte;
import br.com.geradordesignacoes.model.TipoParte;
import br.com.geradordesignacoes.model.TipoParticipacao;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ControleDesignacoes {

    private final Map<Pessoa, Integer> quantidadePorPessoa;
    private final List<Pessoa> pessoasDesignadas;
    private final List<ParticipacaoDesignacao> participacoesDaGeracaoAtual;
    private final HistoricoDesignacoes historico;

    private Pessoa presidente;

    public ControleDesignacoes() {
        quantidadePorPessoa = new HashMap<>();
        pessoasDesignadas = new ArrayList<>();
        participacoesDaGeracaoAtual = new ArrayList<>();
        historico = new HistoricoDesignacoes();
    }

    public ControleDesignacoes(
            HistoricoDesignacoes historico
    ) {
        quantidadePorPessoa = new HashMap<>();
        pessoasDesignadas = new ArrayList<>();
        participacoesDaGeracaoAtual = new ArrayList<>();
        this.historico =
                historico != null
                        ? historico
                        : new HistoricoDesignacoes();

        for (ParticipacaoDesignacao participacao :
                this.historico.participacoes()) {

            registrarHistorico(participacao);
        }
    }

    public ControleDesignacoes(
            List<ParticipacaoDesignacao> historico
    ) {
        this(
                new HistoricoDesignacoes(historico)
        );
    }

    /**
     * Registra uma pessoa na geração atual.
     */
    public void registrar(
            Pessoa pessoa
    ) {
        quantidadePorPessoa.merge(
                pessoa,
                1,
                Integer::sum
        );

        adicionarPessoaSeNecessario(pessoa);
    }

    /**
     * Registra uma nova participação gerada.
     */
    public void registrarParticipacao(
            ParticipacaoDesignacao participacao
    ) {
        historico.adicionar(participacao);
        participacoesDaGeracaoAtual.add(participacao);

        registrar(
                participacao.pessoa()
        );
    }

    /**
     * Carrega participações antigas somente
     * para cálculo e histórico.
     *
     * Não bloqueia a pessoa na escala atual.
     */
    private void registrarHistorico(
            ParticipacaoDesignacao participacao
    ) {
        quantidadePorPessoa.merge(
                participacao.pessoa(),
                1,
                Integer::sum
        );
    }

    /**
     * Adiciona uma pessoa à lista da geração atual
     * somente se ela ainda não estiver presente.
     */
    private void adicionarPessoaSeNecessario(
            Pessoa pessoa
    ) {
        if (!pessoasDesignadas.contains(pessoa)) {
            pessoasDesignadas.add(pessoa);
        }
    }

    public int quantidadeDe(
            Pessoa pessoa
    ) {
        return quantidadePorPessoa.getOrDefault(
                pessoa,
                0
        );
    }

    /**
     * Pessoas que já receberam alguma parte
     * nesta geração atual.
     */
    public List<Pessoa> getPessoasDesignadas() {
        return new ArrayList<>(
                pessoasDesignadas
        );
    }

    /**
     * Histórico completo:
     * histórico recebido + novas participações.
     */
    public List<ParticipacaoDesignacao> getParticipacoes() {
        return historico.participacoes();
    }

    /**
     * Participações criadas na execução atual, sem incluir registros
     * históricos da data que está sendo regenerada.
     */
    public List<ParticipacaoDesignacao> getParticipacoesDaGeracaoAtual() {
        return new ArrayList<>(participacoesDaGeracaoAtual);
    }

    public boolean jaFezParte(
            Pessoa pessoa,
            Parte parte
    ) {
        return historico.jaParticipou(
                pessoa,
                parte
        );
    }

    /**
     * Verifica se a pessoa já realizou, na mesma
     * semana, a parte que entra em conflito com
     * Tesouros da Palavra de Deus ou Joias Espirituais.
     *
     * Regra:
     *
     * DISCURSO_TESOUROS
     *      ↕
     * JOIAS_ESPIRITUAIS
     *
     * O bloqueio considera somente a mesma data.
     * Portanto, realizar Tesouros em uma semana
     * não impede Joias em outra semana.
     */
    public boolean possuiConflitoTesourosJoias(
            Pessoa pessoa,
            Parte parte,
            LocalDate data
    ) {
        if (pessoa == null
                || parte == null
                || data == null) {

            return false;
        }

        TipoParte tipoConflitante;

        if (parte.getTipo()
                == TipoParte.DISCURSO_TESOUROS) {

            tipoConflitante =
                    TipoParte.JOIAS_ESPIRITUAIS;

        } else if (parte.getTipo()
                == TipoParte.JOIAS_ESPIRITUAIS) {

            tipoConflitante =
                    TipoParte.DISCURSO_TESOUROS;

        } else {

            return false;
        }

        return historico.participacoes()
                .stream()
                .anyMatch(
                        participacao ->
                                participacao.pessoa().equals(pessoa)
                                        && participacao.data().equals(data)
                                        && participacao.parte().getTipo()
                                        == tipoConflitante
                );
    }

    public long quantidadeVezesNaParte(
            Pessoa pessoa,
            Parte parte
    ) {
        return participacoesDaParte(
                pessoa,
                parte
        ).count();
    }

    public LocalDate ultimaParticipacaoNaParte(
            Pessoa pessoa,
            Parte parte
    ) {
        return participacoesDaParte(
                pessoa,
                parte
        )
                .map(ParticipacaoDesignacao::data)
                .max(LocalDate::compareTo)
                .orElse(null);
    }

    /**
     * Retorna as participações de uma pessoa
     * em uma determinada parte.
     */
    private java.util.stream.Stream<ParticipacaoDesignacao>
    participacoesDaParte(
            Pessoa pessoa,
            Parte parte
    ) {
        return historico.participacoes()
                .stream()
                .filter(
                        participacao ->
                                participacao.pessoa().equals(pessoa)
                                        && participacao.parte().equals(parte)
                );
    }

    public long quantidadeVezesNaParticipacao(
            Pessoa pessoa,
            Parte parte,
            TipoParticipacao tipoParticipacao
    ) {
        return historico.quantidadeVezesNaParticipacao(
                pessoa,
                parte,
                tipoParticipacao
        );
    }

    /**
     * Conta as participações de uma pessoa em uma seção durante o mês.
     * Usado para distribuir as partes da seção Tesouros como um único rodízio.
     */
    public long quantidadeParticipacoesNaSecaoNoMes(
            Pessoa pessoa,
            SecaoParte secao,
            YearMonth mes
    ) {
        if (pessoa == null || secao == null || mes == null) return 0;
        return historico.participacoes().stream()
                .filter(p -> p.pessoa().equals(pessoa))
                .filter(p -> p.parte().getSecao() == secao)
                .filter(p -> YearMonth.from(p.data()).equals(mes))
                .count();
    }

    /** Conta quantas vezes a pessoa recebeu uma parte específica no mês. */
    public long quantidadeVezesNaParteNoMes(
            Pessoa pessoa,
            Parte parte,
            YearMonth mes
    ) {
        if (pessoa == null || parte == null || mes == null) return 0;
        return historico.participacoes().stream()
                .filter(p -> p.pessoa().equals(pessoa))
                .filter(p -> p.parte().equals(parte))
                .filter(p -> YearMonth.from(p.data()).equals(mes))
                .count();
    }

    public long quantidadeVezesNoMes(
            Pessoa pessoa,
            TipoParticipacao tipoParticipacao,
            YearMonth mes
    ) {
        if (pessoa == null || tipoParticipacao == null || mes == null) return 0;
        return historico.participacoes().stream()
                .filter(p -> p.pessoa().equals(pessoa))
                .filter(p -> p.tipoParticipacao() == tipoParticipacao)
                .filter(p -> YearMonth.from(p.data()).equals(mes))
                .count();
    }

    /**
     * Conta todas as designações de demonstração da pessoa no mês,
     * sem separar responsável e ajudante nem distinguir as salas.
     * A segunda participação só deve ocorrer após a primeira rodada
     * de pessoas elegíveis e disponíveis.
     */
    public long quantidadeParticipacoesDemonstracaoNoMes(
            Pessoa pessoa,
            YearMonth mes
    ) {
        if (pessoa == null || mes == null) return 0;
        return historico.participacoes().stream()
                .filter(p -> p.pessoa().equals(pessoa))
                .filter(p -> p.tipoParticipacao() == TipoParticipacao.RESPONSAVEL
                        || p.tipoParticipacao() == TipoParticipacao.AJUDANTE)
                .filter(p -> YearMonth.from(p.data()).equals(mes))
                .count();
    }

    public long quantidadeVezesDuplaNoMes(
            Pessoa responsavel,
            Pessoa ajudante,
            YearMonth mes
    ) {
        if (responsavel == null || ajudante == null || mes == null) return 0;
        List<ParticipacaoDesignacao> participacoes = historico.participacoes();
        return participacoes.stream()
                .filter(p -> p.pessoa().equals(responsavel))
                .filter(p -> p.tipoParticipacao() == TipoParticipacao.RESPONSAVEL)
                .filter(p -> YearMonth.from(p.data()).equals(mes))
                .filter(p -> participacoes.stream().anyMatch(a ->
                        a.data().equals(p.data())
                                && a.pessoa().equals(ajudante)
                                && a.parte().equals(p.parte())
                                && a.sala() == p.sala()
                                && a.tipoParticipacao() == TipoParticipacao.AJUDANTE))
                .count();
    }

    public void definirPresidente(
            Pessoa presidente
    ) {
        this.presidente = presidente;
    }

    public boolean ehPresidente(
            Pessoa pessoa
    ) {
        return presidente != null
                && presidente.equals(pessoa);
    }
}