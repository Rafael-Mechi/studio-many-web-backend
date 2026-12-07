package many.studio.web_backend.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "anamneses")
public class Anamnese {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private Cliente cliente;

    @ManyToOne
    private Profissional profissional;

    // HÁBITOS DIÁRIOS
    private Boolean tratamentoEsteticoAnterior;
    private String tratamentoEsteticoAnteriorQual;
    private Boolean ingereBebidaAlcoholica;
    private String ingereBebidaAlcoholicaQuantidade;
    private String funcionamentoIntestinal;
    private String qualidadeSono;
    private Boolean praticaAtividadeFisica;
    private String praticaAtividadeFisicaFrequencia;
    private String alimentacao;
    private String alimentacaoPreferencias;
    private Boolean muitoTempoSentada;
    private Boolean anticoncepcional;
    private String anticoncepcionalQual;
    private Boolean cicloMenstrualRegular;
    private Boolean gestante;
    private String gestanteGestacoes;
    private String gestanteTempo;
    private Boolean utilizacaoCosmeticos;
    private String cosmeticosQuais;
    private Boolean exposicaoSol;

    // HISTÓRICO CLÍNICO
    private Boolean tratamentoMedicoAtual;
    private String medicamentoEmUso;
    private Boolean antecedentesAlergicos;
    private String antecedentesAlergicosQuais;
    private Boolean portadorMarcapasso;
    private Boolean hipoHipertensaoArterial;
    private Boolean disturbioCirculatorioTrombose;
    private String disturbioCirculatorioTromboseQual;
    private Boolean disturbioRenal;
    private String disturbioRenalQual;
    private Boolean disturbioHormonal;
    private String disturbioHormonalQual;
    private Boolean epilepsiaConvulsoes;
    private String epilepsiaConvulsoesFrequencia;
    private Boolean antecedenteOncologico;
    private String antecedenteOncologicoQual;
    private Boolean diabetes;
    private String diabetesTipo;
    private Boolean varizesOuLesoes;
    private Boolean antecedentesCirurgicos;
    private String antecedentesCirurgicosQual;
    private String historicoObservacao;

    // AVALIAÇÃO FACIAL
    private Integer fototipo;
    private String biotipo;
    private String estadoCutaneo;
    private Integer grauAcne;
    private String avaliacaoObservacao;

    public Anamnese(){}

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }

    public Profissional getProfissional() {
        return profissional;
    }

    public void setProfissional(Profissional profissional) {
        this.profissional = profissional;
    }

    public Boolean getTratamentoEsteticoAnterior() {
        return tratamentoEsteticoAnterior;
    }

    public void setTratamentoEsteticoAnterior(Boolean tratamentoEsteticoAnterior) {
        this.tratamentoEsteticoAnterior = tratamentoEsteticoAnterior;
    }

    public String getTratamentoEsteticoAnteriorQual() {
        return tratamentoEsteticoAnteriorQual;
    }

    public void setTratamentoEsteticoAnteriorQual(String tratamentoEsteticoAnteriorQual) {
        this.tratamentoEsteticoAnteriorQual = tratamentoEsteticoAnteriorQual;
    }

    public Boolean getIngereBebidaAlcoholica() {
        return ingereBebidaAlcoholica;
    }

    public void setIngereBebidaAlcoholica(Boolean ingereBebidaAlcoholica) {
        this.ingereBebidaAlcoholica = ingereBebidaAlcoholica;
    }

    public String getIngereBebidaAlcoholicaQuantidade() {
        return ingereBebidaAlcoholicaQuantidade;
    }

    public void setIngereBebidaAlcoholicaQuantidade(String ingereBebidaAlcoholicaQuantidade) {
        this.ingereBebidaAlcoholicaQuantidade = ingereBebidaAlcoholicaQuantidade;
    }

    public String getFuncionamentoIntestinal() {
        return funcionamentoIntestinal;
    }

    public void setFuncionamentoIntestinal(String funcionamentoIntestinal) {
        this.funcionamentoIntestinal = funcionamentoIntestinal;
    }

    public String getQualidadeSono() {
        return qualidadeSono;
    }

    public void setQualidadeSono(String qualidadeSono) {
        this.qualidadeSono = qualidadeSono;
    }

    public Boolean getPraticaAtividadeFisica() {
        return praticaAtividadeFisica;
    }

    public void setPraticaAtividadeFisica(Boolean praticaAtividadeFisica) {
        this.praticaAtividadeFisica = praticaAtividadeFisica;
    }

    public String getPraticaAtividadeFisicaFrequencia() {
        return praticaAtividadeFisicaFrequencia;
    }

    public void setPraticaAtividadeFisicaFrequencia(String praticaAtividadeFisicaFrequencia) {
        this.praticaAtividadeFisicaFrequencia = praticaAtividadeFisicaFrequencia;
    }

    public String getAlimentacao() {
        return alimentacao;
    }

    public void setAlimentacao(String alimentacao) {
        this.alimentacao = alimentacao;
    }

    public String getAlimentacaoPreferencias() {
        return alimentacaoPreferencias;
    }

    public void setAlimentacaoPreferencias(String alimentacaoPreferencias) {
        this.alimentacaoPreferencias = alimentacaoPreferencias;
    }

    public Boolean getMuitoTempoSentada() {
        return muitoTempoSentada;
    }

    public void setMuitoTempoSentada(Boolean muitoTempoSentada) {
        this.muitoTempoSentada = muitoTempoSentada;
    }

    public Boolean getAnticoncepcional() {
        return anticoncepcional;
    }

    public void setAnticoncepcional(Boolean anticoncepcional) {
        this.anticoncepcional = anticoncepcional;
    }

    public String getAnticoncepcionalQual() {
        return anticoncepcionalQual;
    }

    public void setAnticoncepcionalQual(String anticoncepcionalQual) {
        this.anticoncepcionalQual = anticoncepcionalQual;
    }

    public Boolean getCicloMenstrualRegular() {
        return cicloMenstrualRegular;
    }

    public void setCicloMenstrualRegular(Boolean cicloMenstrualRegular) {
        this.cicloMenstrualRegular = cicloMenstrualRegular;
    }

    public Boolean getGestante() {
        return gestante;
    }

    public void setGestante(Boolean gestante) {
        this.gestante = gestante;
    }

    public String getGestanteGestacoes() {
        return gestanteGestacoes;
    }

    public void setGestanteGestacoes(String gestanteGestacoes) {
        this.gestanteGestacoes = gestanteGestacoes;
    }

    public String getGestanteTempo() {
        return gestanteTempo;
    }

    public void setGestanteTempo(String gestanteTempo) {
        this.gestanteTempo = gestanteTempo;
    }

    public Boolean getUtilizacaoCosmeticos() {
        return utilizacaoCosmeticos;
    }

    public void setUtilizacaoCosmeticos(Boolean utilizacaoCosmeticos) {
        this.utilizacaoCosmeticos = utilizacaoCosmeticos;
    }

    public String getCosmeticosQuais() {
        return cosmeticosQuais;
    }

    public void setCosmeticosQuais(String cosmeticosQuais) {
        this.cosmeticosQuais = cosmeticosQuais;
    }

    public Boolean getExposicaoSol() {
        return exposicaoSol;
    }

    public void setExposicaoSol(Boolean exposicaoSol) {
        this.exposicaoSol = exposicaoSol;
    }

    public Boolean getTratamentoMedicoAtual() {
        return tratamentoMedicoAtual;
    }

    public void setTratamentoMedicoAtual(Boolean tratamentoMedicoAtual) {
        this.tratamentoMedicoAtual = tratamentoMedicoAtual;
    }

    public String getMedicamentoEmUso() {
        return medicamentoEmUso;
    }

    public void setMedicamentoEmUso(String medicamentoEmUso) {
        this.medicamentoEmUso = medicamentoEmUso;
    }

    public Boolean getAntecedentesAlergicos() {
        return antecedentesAlergicos;
    }

    public void setAntecedentesAlergicos(Boolean antecedentesAlergicos) {
        this.antecedentesAlergicos = antecedentesAlergicos;
    }

    public String getAntecedentesAlergicosQuais() {
        return antecedentesAlergicosQuais;
    }

    public void setAntecedentesAlergicosQuais(String antecedentesAlergicosQuais) {
        this.antecedentesAlergicosQuais = antecedentesAlergicosQuais;
    }

    public Boolean getPortadorMarcapasso() {
        return portadorMarcapasso;
    }

    public void setPortadorMarcapasso(Boolean portadorMarcapasso) {
        this.portadorMarcapasso = portadorMarcapasso;
    }

    public Boolean getHipoHipertensaoArterial() {
        return hipoHipertensaoArterial;
    }

    public void setHipoHipertensaoArterial(Boolean hipoHipertensaoArterial) {
        this.hipoHipertensaoArterial = hipoHipertensaoArterial;
    }

    public Boolean getDisturbioCirculatorioTrombose() {
        return disturbioCirculatorioTrombose;
    }

    public void setDisturbioCirculatorioTrombose(Boolean disturbioCirculatorioTrombose) {
        this.disturbioCirculatorioTrombose = disturbioCirculatorioTrombose;
    }

    public String getDisturbioCirculatorioTromboseQual() {
        return disturbioCirculatorioTromboseQual;
    }

    public void setDisturbioCirculatorioTromboseQual(String disturbioCirculatorioTromboseQual) {
        this.disturbioCirculatorioTromboseQual = disturbioCirculatorioTromboseQual;
    }

    public Boolean getDisturbioRenal() {
        return disturbioRenal;
    }

    public void setDisturbioRenal(Boolean disturbioRenal) {
        this.disturbioRenal = disturbioRenal;
    }

    public String getDisturbioRenalQual() {
        return disturbioRenalQual;
    }

    public void setDisturbioRenalQual(String disturbioRenalQual) {
        this.disturbioRenalQual = disturbioRenalQual;
    }

    public Boolean getDisturbioHormonal() {
        return disturbioHormonal;
    }

    public void setDisturbioHormonal(Boolean disturbioHormonal) {
        this.disturbioHormonal = disturbioHormonal;
    }

    public String getDisturbioHormonalQual() {
        return disturbioHormonalQual;
    }

    public void setDisturbioHormonalQual(String disturbioHormonalQual) {
        this.disturbioHormonalQual = disturbioHormonalQual;
    }

    public Boolean getEpilepsiaConvulsoes() {
        return epilepsiaConvulsoes;
    }

    public void setEpilepsiaConvulsoes(Boolean epilepsiaConvulsoes) {
        this.epilepsiaConvulsoes = epilepsiaConvulsoes;
    }

    public String getEpilepsiaConvulsoesFrequencia() {
        return epilepsiaConvulsoesFrequencia;
    }

    public void setEpilepsiaConvulsoesFrequencia(String epilepsiaConvulsoesFrequencia) {
        this.epilepsiaConvulsoesFrequencia = epilepsiaConvulsoesFrequencia;
    }

    public Boolean getAntecedenteOncologico() {
        return antecedenteOncologico;
    }

    public void setAntecedenteOncologico(Boolean antecedenteOncologico) {
        this.antecedenteOncologico = antecedenteOncologico;
    }

    public String getAntecedenteOncologicoQual() {
        return antecedenteOncologicoQual;
    }

    public void setAntecedenteOncologicoQual(String antecedenteOncologicoQual) {
        this.antecedenteOncologicoQual = antecedenteOncologicoQual;
    }

    public Boolean getDiabetes() {
        return diabetes;
    }

    public void setDiabetes(Boolean diabetes) {
        this.diabetes = diabetes;
    }

    public String getDiabetesTipo() {
        return diabetesTipo;
    }

    public void setDiabetesTipo(String diabetesTipo) {
        this.diabetesTipo = diabetesTipo;
    }

    public Boolean getVarizesOuLesoes() {
        return varizesOuLesoes;
    }

    public void setVarizesOuLesoes(Boolean varizesOuLesoes) {
        this.varizesOuLesoes = varizesOuLesoes;
    }

    public Boolean getAntecedentesCirurgicos() {
        return antecedentesCirurgicos;
    }

    public void setAntecedentesCirurgicos(Boolean antecedentesCirurgicos) {
        this.antecedentesCirurgicos = antecedentesCirurgicos;
    }

    public String getAntecedentesCirurgicosQual() {
        return antecedentesCirurgicosQual;
    }

    public void setAntecedentesCirurgicosQual(String antecedentesCirurgicosQual) {
        this.antecedentesCirurgicosQual = antecedentesCirurgicosQual;
    }

    public String getHistoricoObservacao() {
        return historicoObservacao;
    }

    public void setHistoricoObservacao(String historicoObservacao) {
        this.historicoObservacao = historicoObservacao;
    }

    public Integer getFototipo() {
        return fototipo;
    }

    public void setFototipo(Integer fototipo) {
        this.fototipo = fototipo;
    }

    public String getBiotipo() {
        return biotipo;
    }

    public void setBiotipo(String biotipo) {
        this.biotipo = biotipo;
    }

    public String getEstadoCutaneo() {
        return estadoCutaneo;
    }

    public void setEstadoCutaneo(String estadoCutaneo) {
        this.estadoCutaneo = estadoCutaneo;
    }

    public Integer getGrauAcne() {
        return grauAcne;
    }

    public void setGrauAcne(Integer grauAcne) {
        this.grauAcne = grauAcne;
    }

    public String getAvaliacaoObservacao() {
        return avaliacaoObservacao;
    }

    public void setAvaliacaoObservacao(String avaliacaoObservacao) {
        this.avaliacaoObservacao = avaliacaoObservacao;
    }
}
