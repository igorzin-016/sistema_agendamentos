package br.com.easycrow.dao;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class ConexaoSQLite {

    private static Connection conexao;
    private static final String NOME_BANCO = "banco_easycrow.db";

    public static Connection conectar() {
        try {
            if (conexao != null && !conexao.isClosed()) {
                return conexao;
            }

            // Define o caminho na pasta do usuário (PONTO 1)
            String pastaHome = System.getProperty("user.home") + File.separator + ".easycrow";
            File diretorio = new File(pastaHome);
            
            if (!diretorio.exists()) {
                diretorio.mkdirs(); // Cria a pasta .easycrow se não existir
            }

            String url = "jdbc:sqlite:" + pastaHome + File.separator + NOME_BANCO;
            conexao = DriverManager.getConnection(url);

        } catch (SQLException e) {
            System.err.println("Erro ao conectar ao SQLite: " + e.getMessage());
        }
        return conexao;
    }

    public static void desconectar() {
        try {
            if (conexao != null && !conexao.isClosed()) {
                conexao.close();
            }
        } catch (SQLException e) {
            System.err.println("Erro ao desconectar do SQLite: " + e.getMessage());
        }
    }

    public static void criarTabelaAgendamentos() {
        String sql = "CREATE TABLE IF NOT EXISTS agendamentos (" +
                     "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                     "cliente_nome TEXT NOT NULL," +
                     "cliente_whatsapp TEXT NOT NULL," +
                     "data_hora_inicio TEXT NOT NULL," +
                     "data_hora_fim TEXT NOT NULL," +
                     "status TEXT NOT NULL," +
                     "tipo_agendamento TEXT NOT NULL," +
                     "cor_lead TEXT DEFAULT '#3B82F6'," +
                     "tempo_total_minutos INTEGER DEFAULT 30" +
                     ");";
        executarComando(sql);
        
        try (Connection conn = conectar(); Statement stmt = conn.createStatement()) {
            stmt.execute("ALTER TABLE agendamentos ADD COLUMN cor_lead TEXT DEFAULT '#3B82F6'");
        } catch (SQLException e) {}
        try (Connection conn = conectar(); Statement stmt = conn.createStatement()) {
            stmt.execute("ALTER TABLE agendamentos ADD COLUMN tempo_total_minutos INTEGER DEFAULT 30");
        } catch (SQLException e) {}
    }

    public static void criarTabelaBarbeiros() {
        String sql = "CREATE TABLE IF NOT EXISTS barbeiros (" +
                     "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                     "nome TEXT NOT NULL," +
                     "telefone TEXT" +
                     ");";
        executarComando(sql);
    }

    public static void criarTabelaConfiguracoes() {
        String sql = "CREATE TABLE IF NOT EXISTS configuracoes (" +
                     "chave TEXT PRIMARY KEY," +
                     "valor TEXT" +
                     ");";
        executarComando(sql);
        // Valores iniciais
        executarComando("INSERT OR IGNORE INTO configuracoes VALUES ('texto_reengajamento', 'Olá [Nome], faz tempo que não te vemos! Que tal agendar um novo corte?')");
        executarComando("INSERT OR IGNORE INTO configuracoes VALUES ('preco_corte', '40.00')");
        executarComando("INSERT OR IGNORE INTO configuracoes VALUES ('preco_barba', '25.00')");
        executarComando("INSERT OR IGNORE INTO configuracoes VALUES ('preco_sobrancelha', '15.00')");
    }

    private static void executarComando(String sql) {
        try (Connection conn = conectar(); Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        } catch (SQLException e) {
            System.err.println("Erro ao executar comando: " + e.getMessage());
        }
    }

    public static void inicializarBanco() {
        criarTabelaAgendamentos();
        criarTabelaBarbeiros();
        criarTabelaConfiguracoes();
    }
}
