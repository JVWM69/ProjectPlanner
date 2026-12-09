-- ============================================================================
-- Smart Project Planner (SST) - Database Schema (MySQL 8.x)
-- Placering: src/main/resources/schema.sql
-- ============================================================================

DROP TABLE IF EXISTS SUB_TASK;
DROP TABLE IF EXISTS TASK;
DROP TABLE IF EXISTS SUB_PROJECT;
DROP TABLE IF EXISTS PROJECT;
DROP TABLE IF EXISTS USER_SKILL;
DROP TABLE IF EXISTS SKILL;
DROP TABLE IF EXISTS `USER`;
DROP TABLE IF EXISTS ORGANIZATION;

-- ----------------------------------------------------------------------------
-- 1. ORGANIZATION
-- ----------------------------------------------------------------------------
CREATE TABLE ORGANIZATION (
                              id INT AUTO_INCREMENT PRIMARY KEY,
                              name VARCHAR(100) NOT NULL,
                              cvr_number VARCHAR(20),
                              created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ----------------------------------------------------------------------------
-- 2. USER (backticks pga. reserveret nøgleord i bl.a. H2/SQL)
-- ----------------------------------------------------------------------------
CREATE TABLE `USER` (
                        id INT AUTO_INCREMENT PRIMARY KEY,
                        organization_id INT NOT NULL,
                        created_by_user_id INT NULL,
                        username VARCHAR(50) NOT NULL,
                        email VARCHAR(150) NOT NULL,
                        password_hash VARCHAR(255) NOT NULL,
                        full_name VARCHAR(100) NOT NULL,
                        role ENUM('CHEF', 'PL', 'EMPLOYEE') NOT NULL,
                        daily_capacity_hours DECIMAL(4,2) NOT NULL DEFAULT 7.40,

                        CONSTRAINT uk_user_username UNIQUE (username),
                        CONSTRAINT uk_user_email UNIQUE (email),
                        CONSTRAINT fk_user_organization
                            FOREIGN KEY (organization_id) REFERENCES ORGANIZATION(id)
                                ON DELETE CASCADE,
                        CONSTRAINT fk_user_created_by
                            FOREIGN KEY (created_by_user_id) REFERENCES `USER`(id)
                                ON DELETE SET NULL
);

-- ----------------------------------------------------------------------------
-- 3. SKILL
-- ----------------------------------------------------------------------------
CREATE TABLE SKILL (
                       id INT AUTO_INCREMENT PRIMARY KEY,
                       organization_id INT NOT NULL,
                       name VARCHAR(80) NOT NULL,

                       CONSTRAINT uk_skill_org_name UNIQUE (organization_id, name),
                       CONSTRAINT fk_skill_organization
                           FOREIGN KEY (organization_id) REFERENCES ORGANIZATION(id)
                               ON DELETE CASCADE
);

-- ----------------------------------------------------------------------------
-- 4. USER_SKILL (M:N koblingstabel med sammensat PK, intet auto-genereret id)
-- ----------------------------------------------------------------------------
CREATE TABLE USER_SKILL (
                            user_id INT NOT NULL,
                            skill_id INT NOT NULL,

                            PRIMARY KEY (user_id, skill_id),
                            CONSTRAINT fk_user_skill_user
                                FOREIGN KEY (user_id) REFERENCES `USER`(id)
                                    ON DELETE CASCADE,
                            CONSTRAINT fk_user_skill_skill
                                FOREIGN KEY (skill_id) REFERENCES SKILL(id)
                                    ON DELETE CASCADE
);

-- ----------------------------------------------------------------------------
-- 5. PROJECT (Niveau 1)
-- ----------------------------------------------------------------------------
CREATE TABLE PROJECT (
                         id INT AUTO_INCREMENT PRIMARY KEY,
                         organization_id INT NOT NULL,
                         project_leader_id INT NOT NULL,
                         name VARCHAR(120) NOT NULL,
                         description TEXT,
                         start_date DATE NOT NULL,
                         end_date DATE NOT NULL,
                         status ENUM('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED') NOT NULL DEFAULT 'NOT_STARTED',

                         CONSTRAINT fk_project_organization
                             FOREIGN KEY (organization_id) REFERENCES ORGANIZATION(id)
                                 ON DELETE CASCADE,
                         CONSTRAINT fk_project_leader
                             FOREIGN KEY (project_leader_id) REFERENCES `USER`(id)
                                 ON DELETE RESTRICT
);

-- ----------------------------------------------------------------------------
-- 6. SUB_PROJECT (Niveau 2)
-- ----------------------------------------------------------------------------
CREATE TABLE SUB_PROJECT (
                             id INT AUTO_INCREMENT PRIMARY KEY,
                             project_id INT NOT NULL,
                             name VARCHAR(120) NOT NULL,
                             description TEXT,
                             start_date DATE NOT NULL,
                             end_date DATE NOT NULL,
                             status ENUM('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED') NOT NULL DEFAULT 'NOT_STARTED',

                             CONSTRAINT fk_sub_project_project
                                 FOREIGN KEY (project_id) REFERENCES PROJECT(id)
                                     ON DELETE CASCADE
);

-- ----------------------------------------------------------------------------
-- 7. TASK (Niveau 3)
-- ----------------------------------------------------------------------------
CREATE TABLE TASK (
                      id INT AUTO_INCREMENT PRIMARY KEY,
                      sub_project_id INT NOT NULL,
                      assigned_user_id INT NULL,
                      required_skill_id INT NULL,
                      title VARCHAR(150) NOT NULL,
                      description TEXT,
                      estimated_hours DECIMAL(6,2) NOT NULL DEFAULT 0.00,
                      actual_hours DECIMAL(6,2) NOT NULL DEFAULT 0.00,
                      start_date DATE NOT NULL,
                      end_date DATE NOT NULL,
                      status ENUM('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED') NOT NULL DEFAULT 'NOT_STARTED',
                      allocation_percent INT NOT NULL DEFAULT 100,
                      CONSTRAINT fk_task_sub_project
                          FOREIGN KEY (sub_project_id) REFERENCES SUB_PROJECT(id)
                              ON DELETE CASCADE,
                      CONSTRAINT fk_task_assigned_user
                          FOREIGN KEY (assigned_user_id) REFERENCES `USER`(id)
                              ON DELETE SET NULL,
                      CONSTRAINT fk_task_required_skill
                          FOREIGN KEY (required_skill_id) REFERENCES SKILL(id)
                              ON DELETE SET NULL
);

-- ----------------------------------------------------------------------------
-- 8. SUB_TASK (Niveau 4)
-- ----------------------------------------------------------------------------
CREATE TABLE SUB_TASK (
                          id INT AUTO_INCREMENT PRIMARY KEY,
                          task_id INT NOT NULL,
                          assigned_user_id INT NULL,
                          required_skill_id INT NULL,
                          title VARCHAR(150) NOT NULL,
                          estimated_hours DECIMAL(6,2) NOT NULL DEFAULT 0.00,
                          actual_hours DECIMAL(6,2) NOT NULL DEFAULT 0.00,
                          start_date DATE NOT NULL,
                          end_date DATE NOT NULL,
                          status ENUM('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED') NOT NULL DEFAULT 'NOT_STARTED',
                          allocation_percent INT NOT NULL DEFAULT 100,
                          CONSTRAINT fk_sub_task_task
                              FOREIGN KEY (task_id) REFERENCES TASK(id)
                                  ON DELETE CASCADE,
                          CONSTRAINT fk_sub_task_assigned_user
                              FOREIGN KEY (assigned_user_id) REFERENCES `USER`(id)
                                  ON DELETE SET NULL,
                          CONSTRAINT fk_sub_task_required_skill
                              FOREIGN KEY (required_skill_id) REFERENCES SKILL(id)
                                  ON DELETE SET NULL
);