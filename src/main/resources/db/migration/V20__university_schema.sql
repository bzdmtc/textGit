-- 模块 7：院校库（院校 / 专业 / 历年分数线 / 报录比）

CREATE TABLE university (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name            VARCHAR(100) NOT NULL,
    province        VARCHAR(32)  NOT NULL,
    city            VARCHAR(32)  NULL,
    level           VARCHAR(32)  NULL, -- 985 / 211 / 双一流 / 普通
    type            VARCHAR(32)  NULL, -- 综合 / 理工 / 师范 / 财经 / 政法
    logo_url        VARCHAR(500) NULL,
    website         VARCHAR(255) NULL,
    introduction    LONGTEXT NULL,
    featured        TINYINT(1)           NOT NULL DEFAULT 0,
    sort            INT           NOT NULL DEFAULT 0,
    status          VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE',
    owner_user_id   BIGINT        NULL,
    created_at      DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    updated_at      DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    CONSTRAINT ux_university_name UNIQUE (name),
    CONSTRAINT fk_university_owner FOREIGN KEY (owner_user_id) REFERENCES sys_user(id)
);

CREATE INDEX ix_university_status_province ON university(status, province);
CREATE INDEX ix_university_status_level ON university(status, level);
CREATE INDEX ix_university_featured_sort ON university(featured, sort);

CREATE TABLE university_major (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    university_id   BIGINT        NOT NULL,
    name            VARCHAR(100) NOT NULL,
    code            VARCHAR(32)  NULL,
    degree_type     VARCHAR(16)  NOT NULL DEFAULT '学硕', -- 学硕/专硕
    duration        VARCHAR(16)  NULL,
    tuition         DECIMAL(10,2) NULL,
    exam_subjects   VARCHAR(255) NULL,
    introduction    LONGTEXT NULL,
    sort            INT           NOT NULL DEFAULT 0,
    status          VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE',
    created_at      DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    updated_at      DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    CONSTRAINT ux_university_major_name UNIQUE (university_id, name, degree_type),
    CONSTRAINT fk_university_major_university FOREIGN KEY (university_id) REFERENCES university(id)
);

CREATE INDEX ix_university_major_university ON university_major(university_id, status, sort);

CREATE TABLE score_line (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    university_id   BIGINT       NOT NULL,
    major_id        BIGINT       NOT NULL,
    year            INT          NOT NULL,
    degree_type     VARCHAR(16) NOT NULL,
    political       INT          NULL,
    english         INT          NULL,
    math            INT          NULL,
    major_score     INT          NULL,
    total           INT          NOT NULL,
    created_at      DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    updated_at      DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    CONSTRAINT ux_score_line_major_year UNIQUE (major_id, year),
    CONSTRAINT fk_score_line_university FOREIGN KEY (university_id) REFERENCES university(id),
    CONSTRAINT fk_score_line_major FOREIGN KEY (major_id) REFERENCES university_major(id)
);

CREATE INDEX ix_score_line_university_year ON score_line(university_id, year);

CREATE TABLE admission_stat (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    university_id   BIGINT       NOT NULL,
    major_id        BIGINT       NOT NULL,
    year            INT          NOT NULL,
    applicants      INT          NOT NULL DEFAULT 0,
    admitted        INT          NOT NULL DEFAULT 0,
    ratio           DECIMAL(6,2) NULL,
    min_score       INT          NULL,
    created_at      DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    updated_at      DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    CONSTRAINT ux_admission_stat_major_year UNIQUE (major_id, year),
    CONSTRAINT fk_admission_stat_university FOREIGN KEY (university_id) REFERENCES university(id),
    CONSTRAINT fk_admission_stat_major FOREIGN KEY (major_id) REFERENCES university_major(id)
);

CREATE INDEX ix_admission_stat_university_year ON admission_stat(university_id, year);
