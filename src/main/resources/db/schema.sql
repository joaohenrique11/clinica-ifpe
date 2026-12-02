-- =====================================================================
--  Clínica MVP - Esquema do banco de dados (MySQL 8+)
--  Baseado no modelo EER (MySQL Workbench) enviado, com acréscimos
--  necessários para atender aos requisitos funcionais:
--   * Usuario (login), Genero, Ativo (inativação), AssistenciaEspecial
--   * Evolucao, Prescricao, ExameSolicitado (prontuário)
--   * FinalizadaEm / Assinatura na Consulta
-- =====================================================================

CREATE TABLE IF NOT EXISTS Atendente (
  CPF            VARCHAR(11)  NOT NULL,
  Nome           VARCHAR(100) NOT NULL,
  DataNascimento DATE         NOT NULL,
  Genero         VARCHAR(30)  NOT NULL,
  Endereco       VARCHAR(255) NOT NULL,
  Ativo          TINYINT(1)   NOT NULL DEFAULT 1,
  PRIMARY KEY (CPF)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS Medico (
  CRM            VARCHAR(20)  NOT NULL,
  CPF            VARCHAR(11)  NOT NULL,
  Nome           VARCHAR(100) NOT NULL,
  DataNascimento DATE         NOT NULL,
  Genero         VARCHAR(30)  NOT NULL,
  Endereco       VARCHAR(255) NOT NULL,
  Especialidade  VARCHAR(80)  NOT NULL,
  Ativo          TINYINT(1)   NOT NULL DEFAULT 1,
  PRIMARY KEY (CRM),
  UNIQUE KEY uq_medico_cpf (CPF)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS Paciente (
  CPF                 VARCHAR(11)  NOT NULL,
  Nome                VARCHAR(100) NOT NULL,
  DataNascimento      DATE         NOT NULL,
  Genero              VARCHAR(30)  NOT NULL,
  Endereco            VARCHAR(255) NOT NULL,
  AssistenciaEspecial VARCHAR(255) NULL,
  PRIMARY KEY (CPF)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS Prontuario (
  idProntuario   INT  NOT NULL AUTO_INCREMENT,
  Alergias       TEXT NULL,
  HistoricoSaude TEXT NULL,
  Observacoes    TEXT NULL,
  Paciente_CPF   VARCHAR(11) NOT NULL,
  PRIMARY KEY (idProntuario),
  UNIQUE KEY uq_prontuario_paciente (Paciente_CPF),
  CONSTRAINT fk_prontuario_paciente FOREIGN KEY (Paciente_CPF) REFERENCES Paciente (CPF)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS TelefoneAtendente (
  Atendente_CPF  VARCHAR(11) NOT NULL,
  NumeroTelefone VARCHAR(25) NOT NULL,
  PRIMARY KEY (Atendente_CPF, NumeroTelefone),
  CONSTRAINT fk_tel_atendente FOREIGN KEY (Atendente_CPF) REFERENCES Atendente (CPF) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS TelefoneMedico (
  Medico_CRM     VARCHAR(20) NOT NULL,
  NumeroTelefone VARCHAR(25) NOT NULL,
  PRIMARY KEY (Medico_CRM, NumeroTelefone),
  CONSTRAINT fk_tel_medico FOREIGN KEY (Medico_CRM) REFERENCES Medico (CRM) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS TelefonePaciente (
  Paciente_CPF   VARCHAR(11) NOT NULL,
  NumeroTelefone VARCHAR(25) NOT NULL,
  PRIMARY KEY (Paciente_CPF, NumeroTelefone),
  CONSTRAINT fk_tel_paciente FOREIGN KEY (Paciente_CPF) REFERENCES Paciente (CPF) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Credenciais de acesso (login = CPF). Tipo: ATENDENTE ou MEDICO
CREATE TABLE IF NOT EXISTS Usuario (
  CPF       VARCHAR(11)  NOT NULL,
  Tipo      VARCHAR(10)  NOT NULL,
  SenhaHash VARCHAR(255) NOT NULL,
  PRIMARY KEY (CPF)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS Consultorio (
  idConsultorio  INT         NOT NULL AUTO_INCREMENT,
  Sala           VARCHAR(45) NOT NULL,
  StatusOcupacao VARCHAR(45) NOT NULL DEFAULT 'LIVRE',
  PRIMARY KEY (idConsultorio)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- DiaSemana: 1 = segunda ... 7 = domingo (padrão ISO / java.time.DayOfWeek)
CREATE TABLE IF NOT EXISTS AgendaMedica (
  idAgenda      INT         NOT NULL AUTO_INCREMENT,
  DiaSemana     TINYINT     NOT NULL,
  HorarioInicio TIME        NOT NULL,
  HorarioFim    TIME        NOT NULL,
  Medico_CRM    VARCHAR(20) NOT NULL,
  PRIMARY KEY (idAgenda),
  KEY idx_agenda_medico (Medico_CRM),
  CONSTRAINT fk_agenda_medico FOREIGN KEY (Medico_CRM) REFERENCES Medico (CRM)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Status: AGENDADA, CANCELADA, FINALIZADA
CREATE TABLE IF NOT EXISTS Consulta (
  idConsulta                INT          NOT NULL AUTO_INCREMENT,
  Consultorio_idConsultorio INT          NULL,
  Paciente_CPF              VARCHAR(11)  NOT NULL,
  Medico_CRM                VARCHAR(20)  NOT NULL,
  Atendente_CPF             VARCHAR(11)  NOT NULL,
  Status                    VARCHAR(20)  NOT NULL DEFAULT 'AGENDADA',
  MotivoConsulta            TEXT         NULL,
  Data                      DATE         NOT NULL,
  HorarioComeco             TIME         NOT NULL,
  HorarioFim                TIME         NOT NULL,
  FinalizadaEm              DATETIME     NULL,
  Assinatura                VARCHAR(500) NULL,
  PRIMARY KEY (idConsulta),
  KEY idx_consulta_data (Data),
  KEY idx_consulta_medico (Medico_CRM, Data),
  KEY idx_consulta_paciente (Paciente_CPF),
  CONSTRAINT fk_consulta_consultorio FOREIGN KEY (Consultorio_idConsultorio) REFERENCES Consultorio (idConsultorio) ON DELETE SET NULL,
  CONSTRAINT fk_consulta_paciente    FOREIGN KEY (Paciente_CPF)  REFERENCES Paciente (CPF),
  CONSTRAINT fk_consulta_medico      FOREIGN KEY (Medico_CRM)    REFERENCES Medico (CRM),
  CONSTRAINT fk_consulta_atendente   FOREIGN KEY (Atendente_CPF) REFERENCES Atendente (CPF)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS Evolucao (
  idEvolucao          INT         NOT NULL AUTO_INCREMENT,
  Consulta_idConsulta INT         NOT NULL,
  Anotacoes           TEXT        NOT NULL,
  CID                 VARCHAR(10) NULL,
  RegistradaEm        DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (idEvolucao),
  CONSTRAINT fk_evolucao_consulta FOREIGN KEY (Consulta_idConsulta) REFERENCES Consulta (idConsulta)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS Prescricao (
  idPrescricao        INT          NOT NULL AUTO_INCREMENT,
  Consulta_idConsulta INT          NOT NULL,
  Medicamento         VARCHAR(150) NOT NULL,
  Dosagem             VARCHAR(100) NOT NULL,
  Posologia           VARCHAR(255) NULL,
  CriadoEm            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (idPrescricao),
  CONSTRAINT fk_prescricao_consulta FOREIGN KEY (Consulta_idConsulta) REFERENCES Consulta (idConsulta)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS ExameSolicitado (
  idExame             INT          NOT NULL AUTO_INCREMENT,
  Consulta_idConsulta INT          NOT NULL,
  Tipo                VARCHAR(20)  NOT NULL,
  Descricao           VARCHAR(200) NOT NULL,
  CriadoEm            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (idExame),
  CONSTRAINT fk_exame_consulta FOREIGN KEY (Consulta_idConsulta) REFERENCES Consulta (idConsulta)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Visão unificada usada pelo "Histórico de usuários cadastrados"
CREATE OR REPLACE VIEW vw_usuarios AS
  SELECT 'PACIENTE' AS Tipo, CPF AS IdUsuario, Nome, CPF, '' AS Especialidade, 1 AS Ativo FROM Paciente
  UNION ALL
  SELECT 'ATENDENTE', CPF, Nome, CPF, '', Ativo FROM Atendente
  UNION ALL
  SELECT 'MEDICO', CRM, Nome, CPF, Especialidade, Ativo FROM Medico;
