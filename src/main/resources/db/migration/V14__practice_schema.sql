-- 模块 6：题库与考试（题目/选项/试卷/作答/错题本）

CREATE TABLE question (
    id            BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    subject       VARCHAR(32)   NOT NULL,
    chapter       VARCHAR(100)  NOT NULL,
    type          VARCHAR(16)   NOT NULL, -- SINGLE / MULTIPLE / JUDGE
    stem          VARCHAR(2000) NOT NULL,
    analysis      VARCHAR(4000) NULL,
    difficulty    INT            NOT NULL DEFAULT 3,
    status        VARCHAR(16)   NOT NULL DEFAULT 'ACTIVE', -- ACTIVE / DISABLED
    owner_user_id BIGINT         NULL,
    created_at    DATETIME(3)   NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    updated_at    DATETIME(3)   NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    CONSTRAINT ck_question_type CHECK (type IN ('SINGLE', 'MULTIPLE', 'JUDGE')),
    CONSTRAINT ck_question_difficulty CHECK (difficulty BETWEEN 1 AND 5),
    CONSTRAINT ck_question_status CHECK (status IN ('ACTIVE', 'DISABLED')),
    CONSTRAINT fk_question_owner FOREIGN KEY (owner_user_id) REFERENCES sys_user(id)
);

CREATE INDEX ix_question_subject_chapter ON question(subject, chapter);
CREATE INDEX ix_question_type ON question(type);
CREATE INDEX ix_question_status ON question(status);
CREATE INDEX ix_question_owner ON question(owner_user_id);

CREATE TABLE question_option (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    question_id BIGINT         NOT NULL,
    label       VARCHAR(8)    NOT NULL,
    content     VARCHAR(1000) NOT NULL,
    is_correct  TINYINT(1)            NOT NULL DEFAULT 0,
    sort        INT            NOT NULL DEFAULT 0,
    created_at  DATETIME(3)   NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    updated_at  DATETIME(3)   NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    CONSTRAINT ux_question_option_label UNIQUE (question_id, label),
    CONSTRAINT fk_question_option_question FOREIGN KEY (question_id) REFERENCES question(id)
);

CREATE INDEX ix_question_option_question ON question_option(question_id);

CREATE TABLE paper (
    id            BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    title         VARCHAR(200)  NOT NULL,
    type          VARCHAR(16)   NOT NULL, -- CHAPTER / PAST / MOCK
    subject       VARCHAR(32)   NOT NULL,
    chapter       VARCHAR(100)  NULL,
    description   VARCHAR(1000) NULL,
    total_score   DECIMAL(8,2)   NOT NULL DEFAULT 0,
    duration_min  INT            NOT NULL DEFAULT 0,
    status        VARCHAR(16)   NOT NULL DEFAULT 'DRAFT', -- DRAFT / PUBLISHED / OFF
    owner_user_id BIGINT         NULL,
    created_at    DATETIME(3)   NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    updated_at    DATETIME(3)   NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    CONSTRAINT ck_paper_type CHECK (type IN ('CHAPTER', 'PAST', 'MOCK')),
    CONSTRAINT ck_paper_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'OFF')),
    CONSTRAINT fk_paper_owner FOREIGN KEY (owner_user_id) REFERENCES sys_user(id)
);

CREATE INDEX ix_paper_type_status ON paper(type, status);
CREATE INDEX ix_paper_subject ON paper(subject);
CREATE INDEX ix_paper_owner ON paper(owner_user_id);

CREATE TABLE paper_question (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    paper_id    BIGINT       NOT NULL,
    question_id BIGINT       NOT NULL,
    score       DECIMAL(6,2) NOT NULL DEFAULT 5,
    sort        INT          NOT NULL DEFAULT 0,
    created_at  DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    updated_at  DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    CONSTRAINT ux_paper_question UNIQUE (paper_id, question_id),
    CONSTRAINT ck_paper_question_score CHECK (score > 0),
    CONSTRAINT fk_paper_question_paper FOREIGN KEY (paper_id) REFERENCES paper(id),
    CONSTRAINT fk_paper_question_question FOREIGN KEY (question_id) REFERENCES question(id)
);

CREATE INDEX ix_paper_question_paper ON paper_question(paper_id);
CREATE INDEX ix_paper_question_question ON paper_question(question_id);

CREATE TABLE exam_record (
    id             BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id        BIGINT        NOT NULL,
    paper_id       BIGINT        NULL,
    mode           VARCHAR(16)  NOT NULL, -- PRACTICE / EXAM
    source         VARCHAR(16)  NOT NULL DEFAULT 'NORMAL', -- NORMAL / WRONG
    subject        VARCHAR(32)  NULL,
    chapter        VARCHAR(100) NULL,
    title          VARCHAR(200) NOT NULL,
    started_at     DATETIME(3)  NOT NULL,
    submitted_at   DATETIME(3)  NULL,
    deadline_at    DATETIME(3)  NULL,
    score          DECIMAL(8,2)  NULL,
    total_score    DECIMAL(8,2)  NOT NULL DEFAULT 0,
    correct_count  INT           NOT NULL DEFAULT 0,
    wrong_count    INT           NOT NULL DEFAULT 0,
    question_count INT           NOT NULL DEFAULT 0,
    status         VARCHAR(16)  NOT NULL DEFAULT 'IN_PROGRESS', -- IN_PROGRESS / SUBMITTED
    created_at     DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    updated_at     DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    CONSTRAINT ck_exam_record_mode CHECK (mode IN ('PRACTICE', 'EXAM')),
    CONSTRAINT ck_exam_record_source CHECK (source IN ('NORMAL', 'WRONG')),
    CONSTRAINT ck_exam_record_status CHECK (status IN ('IN_PROGRESS', 'SUBMITTED')),
    CONSTRAINT fk_exam_record_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
    CONSTRAINT fk_exam_record_paper FOREIGN KEY (paper_id) REFERENCES paper(id)
);

CREATE INDEX ix_exam_record_user_created ON exam_record(user_id, created_at);
CREATE INDEX ix_exam_record_user_status ON exam_record(user_id, status);
CREATE INDEX ix_exam_record_paper ON exam_record(paper_id);

CREATE TABLE exam_answer (
    id                BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    record_id         BIGINT        NOT NULL,
    question_id       BIGINT        NOT NULL,
    answer            VARCHAR(32)  NULL,
    is_correct        TINYINT(1)           NULL,
    score             DECIMAL(6,2)  NULL,
    question_snapshot LONGTEXT NOT NULL,
    created_at        DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    updated_at        DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    CONSTRAINT ux_exam_answer_record_question UNIQUE (record_id, question_id),
    CONSTRAINT fk_exam_answer_record FOREIGN KEY (record_id) REFERENCES exam_record(id),
    CONSTRAINT fk_exam_answer_question FOREIGN KEY (question_id) REFERENCES question(id)
);

CREATE INDEX ix_exam_answer_record ON exam_answer(record_id);

CREATE TABLE wrong_question (
    id            BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id       BIGINT       NOT NULL,
    question_id   BIGINT       NOT NULL,
    wrong_count   INT          NOT NULL DEFAULT 1,
    last_wrong_at DATETIME(3) NOT NULL,
    mastered      TINYINT(1)          NOT NULL DEFAULT 0,
    created_at    DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    updated_at    DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    CONSTRAINT ux_wrong_question_user_question UNIQUE (user_id, question_id),
    CONSTRAINT fk_wrong_question_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
    CONSTRAINT fk_wrong_question_question FOREIGN KEY (question_id) REFERENCES question(id)
);

CREATE INDEX ix_wrong_question_user_mastered ON wrong_question(user_id, mastered);
CREATE INDEX ix_wrong_question_question ON wrong_question(question_id);
