package br.com.easycrow.model;

import java.time.LocalDateTime;

public class Agendamento {
    private int id;
    private String clienteNome;
    private String clienteWhatsapp;
    private LocalDateTime dataHoraInicio;
    private LocalDateTime dataHoraFim;
    private String status; 
    private String tipoAgendamento; 
    private String corLead;
    private int tempoTotalMinutos; // Nova Propriedade (PARTE 1)

    public Agendamento(int id, String clienteNome, String clienteWhatsapp,
                       LocalDateTime dataHoraInicio, LocalDateTime dataHoraFim,
                       String status, String tipoAgendamento, String corLead, int tempoTotalMinutos) {
        this.id = id;
        this.clienteNome = clienteNome;
        this.clienteWhatsapp = clienteWhatsapp;
        this.dataHoraInicio = dataHoraInicio;
        this.dataHoraFim = dataHoraFim;
        this.status = status;
        this.tipoAgendamento = tipoAgendamento;
        this.corLead = corLead;
        this.tempoTotalMinutos = tempoTotalMinutos;
    }

    public Agendamento(String clienteNome, String clienteWhatsapp,
                       LocalDateTime dataHoraInicio, LocalDateTime dataHoraFim,
                       String status, String tipoAgendamento, String corLead, int tempoTotalMinutos) {
        this(-1, clienteNome, clienteWhatsapp, dataHoraInicio, dataHoraFim, status, tipoAgendamento, corLead, tempoTotalMinutos);
    }

    // Getters e Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getClienteNome() { return clienteNome; }
    public void setClienteNome(String clienteNome) { this.clienteNome = clienteNome; }
    public String getClienteWhatsapp() { return clienteWhatsapp; }
    public void setClienteWhatsapp(String clienteWhatsapp) { this.clienteWhatsapp = clienteWhatsapp; }
    public LocalDateTime getDataHoraInicio() { return dataHoraInicio; }
    public void setDataHoraInicio(LocalDateTime dataHoraInicio) { this.dataHoraInicio = dataHoraInicio; }
    public LocalDateTime getDataHoraFim() { return dataHoraFim; }
    public void setDataHoraFim(LocalDateTime dataHoraFim) { this.dataHoraFim = dataHoraFim; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getTipoAgendamento() { return tipoAgendamento; }
    public void setTipoAgendamento(String tipoAgendamento) { this.tipoAgendamento = tipoAgendamento; }
    public String getCorLead() { return corLead; }
    public void setCorLead(String corLead) { this.corLead = corLead; }
    public int getTempoTotalMinutos() { return tempoTotalMinutos; }
    public void setTempoTotalMinutos(int tempoTotalMinutos) { this.tempoTotalMinutos = tempoTotalMinutos; }

    @Override
    public String toString() { return "Agendamento{" + "id=" + id + ", nome='" + clienteNome + "'}"; }
}
