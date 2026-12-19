-- 模块 2：课程与内容
-- 讲师、课程、章节、课时、文章、资料、Banner

CREATE TABLE teacher (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name            VARCHAR(64)  NOT NULL,
    title           VARCHAR(64)  NULL,
    avatar          VARCHAR(500) NULL,
    subject         VARCHAR(32)  NULL,
    introduction    LONGTEXT NULL,
    sort            INT           NOT NULL DEFAULT 0,
    status          VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE',
    owner_user_id   BIGINT        NULL,
    created_at      DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    updated_at      DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    CONSTRAINT fk_teacher_owner FOREIGN KEY (owner_user_id) REFERENCES sys_user(id)
);

CREATE INDEX ix_teacher_status_sort ON teacher(status, sort);
CREATE INDEX ix_teacher_owner ON teacher(owner_user_id);

CREATE TABLE course (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    title           VARCHAR(200) NOT NULL,
    subtitle        VARCHAR(255) NULL,
    subject         VARCHAR(32)  NOT NULL,
    stage           VARCHAR(32)  NOT NULL,
    cover_url       VARCHAR(500) NULL,
    description     LONGTEXT NULL,
    price           DECIMAL(10,2) NOT NULL DEFAULT 0,
    original_price  DECIMAL(10,2) NULL,
    rating          DECIMAL(3,2)  NOT NULL DEFAULT 5.00,
    student_count   INT           NOT NULL DEFAULT 0,
    status          VARCHAR(16)  NOT NULL DEFAULT 'DRAFT',
    owner_user_id   BIGINT        NULL,
    created_at      DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    updated_at      DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    CONSTRAINT fk_course_owner FOREIGN KEY (owner_user_id) REFERENCES sys_user(id)
);

CREATE INDEX ix_course_status_subject_stage ON course(status, subject, stage);
CREATE INDEX ix_course_owner ON course(owner_user_id);
CREATE INDEX ix_course_created ON course(created_at);

CREATE TABLE course_teacher (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    course_id       BIGINT NOT NULL,
    teacher_id      BIGINT NOT NULL,
    sort            INT    NOT NULL DEFAULT 0,
    CONSTRAINT fk_course_teacher_course FOREIGN KEY (course_id) REFERENCES course(id),
    CONSTRAINT fk_course_teacher_teacher FOREIGN KEY (teacher_id) REFERENCES teacher(id)
);

CREATE UNIQUE INDEX ux_course_teacher ON course_teacher(course_id, teacher_id);
CREATE INDEX ix_course_teacher_teacher ON course_teacher(teacher_id);

CREATE TABLE course_chapter (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    course_id       BIGINT NOT NULL,
    title           VARCHAR(200) NOT NULL,
    sort            INT    NOT NULL DEFAULT 0,
    created_at      DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    updated_at      DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    CONSTRAINT fk_chapter_course FOREIGN KEY (course_id) REFERENCES course(id)
);

CREATE INDEX ix_chapter_course_sort ON course_chapter(course_id, sort);

CREATE TABLE course_lesson (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    chapter_id      BIGINT NOT NULL,
    title           VARCHAR(200) NOT NULL,
    video_url       VARCHAR(500) NULL,
    duration_sec    INT    NOT NULL DEFAULT 0,
    is_trial        TINYINT(1)    NOT NULL DEFAULT 0,
    sort            INT    NOT NULL DEFAULT 0,
    status          VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    created_at      DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    updated_at      DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    CONSTRAINT fk_lesson_chapter FOREIGN KEY (chapter_id) REFERENCES course_chapter(id)
);

CREATE INDEX ix_lesson_chapter_sort ON course_lesson(chapter_id, sort);

CREATE TABLE article_category (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name            VARCHAR(64) NOT NULL,
    sort            INT          NOT NULL DEFAULT 0,
    created_at      DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    updated_at      DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3))
);

CREATE TABLE article (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    category_id     BIGINT        NULL,
    title           VARCHAR(200) NOT NULL,
    summary         VARCHAR(500) NULL,
    cover_url       VARCHAR(500) NULL,
    content_html    LONGTEXT NULL,
    author          VARCHAR(64)  NULL,
    status          VARCHAR(16)  NOT NULL DEFAULT 'DRAFT',
    published_at    DATETIME(3)  NULL,
    view_count      INT           NOT NULL DEFAULT 0,
    owner_user_id   BIGINT        NULL,
    created_at      DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    updated_at      DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    CONSTRAINT fk_article_category FOREIGN KEY (category_id) REFERENCES article_category(id),
    CONSTRAINT fk_article_owner FOREIGN KEY (owner_user_id) REFERENCES sys_user(id)
);

CREATE INDEX ix_article_status_published ON article(status, published_at);
CREATE INDEX ix_article_category ON article(category_id);
CREATE INDEX ix_article_owner ON article(owner_user_id);

CREATE TABLE material (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    title           VARCHAR(200) NOT NULL,
    subject         VARCHAR(32)  NULL,
    file_url        VARCHAR(500) NOT NULL,
    file_size       BIGINT        NOT NULL DEFAULT 0,
    download_count  INT           NOT NULL DEFAULT 0,
    status          VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE',
    owner_user_id   BIGINT        NULL,
    created_at      DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    updated_at      DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    CONSTRAINT fk_material_owner FOREIGN KEY (owner_user_id) REFERENCES sys_user(id)
);

CREATE INDEX ix_material_status_subject ON material(status, subject);
CREATE INDEX ix_material_owner ON material(owner_user_id);

CREATE TABLE banner (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    title           VARCHAR(128) NOT NULL,
    image_url       VARCHAR(500) NOT NULL,
    link_url        VARCHAR(500) NULL,
    sort            INT           NOT NULL DEFAULT 0,
    status          VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE',
    start_at        DATETIME(3)  NULL,
    end_at          DATETIME(3)  NULL,
    created_at      DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
    updated_at      DATETIME(3)  NOT NULL DEFAULT (UTC_TIMESTAMP(3))
);

CREATE INDEX ix_banner_status_sort ON banner(status, sort);
