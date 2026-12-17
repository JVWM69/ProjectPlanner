-- 1. ORGANIZATIONS
INSERT INTO ORGANIZATION (id, name, registration_number) VALUES
                                                    (1, 'Nordic Tech ApS', '34567890'),
                                                    (2, 'Other Corp A/S',  '99887766');

-- 2. USERS (password_hash is BCrypt for '12345')
INSERT INTO `USER` (id, organization_id, created_by_user_id, username, email, password_hash, full_name, role, daily_capacity_hours) VALUES
                                                                                                                                        (1, 1, NULL, 'william', 'william@nordictechaps.com', '$2a$10$7EqJtq98hPqEX7fNZaFWoOHiZ8n9v8W7xJ6sK5v1b2n3m4p5q6r7s', 'William Larsen', 'CEO',      7.40),
                                                                                                                                        (2, 1, 1,    'jensen',  'jensen@nordictechaps.com',  '$2a$10$7EqJtq98hPqEX7fNZaFWoOHiZ8n9v8W7xJ6sK5v1b2n3m4p5q6r7s', 'Mads Jensen',    'PROJECT_MANAGER', 7.40),
                                                                                                                                        (3, 1, 1,    'sofie',   'sofie@nordictechaps.com',   '$2a$10$7EqJtq98hPqEX7fNZaFWoOHiZ8n9v8W7xJ6sK5v1b2n3m4p5q6r7s', 'Sofie Holm',     'EMPLOYEE', 7.40),
                                                                                                                                        (4, 1, 1,    'mikkel',  'mikkel@nordictechaps.com',  '$2a$10$7EqJtq98hPqEX7fNZaFWoOHiZ8n9v8W7xJ6sK5v1b2n3m4p5q6r7s', 'Mikkel Krogh',   'EMPLOYEE', 6.00),
                                                                                                                                        (5, 2, NULL, 'anders',  'anders@othercorpas.com',    '$2a$10$7EqJtq98hPqEX7fNZaFWoOHiZ8n9v8W7xJ6sK5v1b2n3m4p5q6r7s', 'Anders Bak',     'CEO',      7.40);

-- 3. SKILLS
INSERT INTO SKILL (id, organization_id, name) VALUES
                                                  (1, 1, 'Java & Spring'),
                                                  (2, 1, 'Frontend & UI'),
                                                  (3, 1, 'SQL & Database'),
                                                  (4, 1, 'QA & Testing'),
                                                  (5, 2, 'Java & Spring');

-- 4. USER_SKILL
INSERT INTO USER_SKILL (user_id, skill_id) VALUES
                                               (2, 1), (2, 3),
                                               (3, 1), (3, 2), (3, 4),
                                               (4, 2), (4, 3);

-- 5. PROJECTS (3 in Org 1 with different deadlines/statuses, 1 in Org 2)
INSERT INTO PROJECT (id, organization_id, project_leader_id, name, description, start_date, end_date, status) VALUES
                                                                                                                  (1, 1, 2, 'SPP Platform v1.0',     'Core project planning & resource allocation web app', '2026-11-15', '2026-12-11', 'IN_PROGRESS'),
                                                                                                                  (2, 1, 2, 'Customer Portal',       'Self-service reporting dashboard for clients',        '2026-12-01', '2026-12-22', 'IN_PROGRESS'),
                                                                                                                  (3, 1, 1, 'Q1 Security Audit',     'ISO compliance & penetration test prep',              '2027-01-05', '2027-01-29', 'NOT_STARTED'),
                                                                                                                  (4, 2, 5, 'Other Corp Internal',   'Should not appear for Org 1',                         '2026-12-01', '2026-12-31', 'IN_PROGRESS');

-- 6. SUB_PROJECTS
INSERT INTO SUB_PROJECT (id, project_id, name, description, start_date, end_date, status) VALUES
                                                                                              (1, 1, 'Authentication & Team', 'Login, registration, and role management',    '2026-11-15', '2026-12-04', 'IN_PROGRESS'),
                                                                                              (2, 1, 'Dashboard & Timeline',  'Bottlenecks, daily load, and project tree',   '2026-11-25', '2026-12-11', 'IN_PROGRESS'),
                                                                                              (3, 2, 'Data Export Module',    'CSV/PDF export and charts',                   '2026-12-01', '2026-12-22', 'NOT_STARTED');

-- 7. TASKS (mix of Bottlenecks, Today's active work, Completed, and Sprint Backlog)
INSERT INTO TASK (id, sub_project_id, assigned_user_id, required_skill_id, title, description, estimated_hours, actual_hours, start_date, end_date, status, allocation_percent) VALUES
-- Completed
(1, 1, 3,    3, 'Database schema & MySQL setup',   'Tables, FKs, and seed data',                 8.00,  7.50, '2026-11-16', '2026-11-20', 'COMPLETED',   100),
-- Bottlenecks (over estimated hours or tight deadline)
(2, 1, 4,    1, 'Session & BCrypt login flow',     'Running behind due to session edge cases',  10.00, 13.50, '2026-11-25', '2026-12-03', 'IN_PROGRESS', 100),
(3, 2, 3,    2, 'Wireframe polish',                'Responsive Bootstrap cards & nav',          12.00, 14.00, '2026-11-28', '2026-12-03', 'IN_PROGRESS',  80),
-- Today's active work (around 2026-12-02)
(4, 2, 3,    2, 'Dashboard Wireframes 1 & 2',      'Connect Thymeleaf model to 3-column board', 16.00,  6.00, '2026-12-01', '2026-12-06', 'IN_PROGRESS', 100),
(5, 2, 2,    1, 'TimeCalculationService metrics',  'Daily hours per user & bottleneck alerts',  14.00,  5.00, '2026-12-01', '2026-12-08', 'IN_PROGRESS',  60),
-- Sprint Backlog (NOT_STARTED, assigned & unassigned)
(6, 1, NULL, 1, 'Role-Based Access Control',       'CEO, PROJECT_MANAGER, and EMPLOYEE route guards', 12.00,  0.00, '2026-12-05', '2026-12-10', 'NOT_STARTED', 100),
(7, 2, 4,    4, 'Integration test suite',          'End-to-end controller & repo tests',        10.00,  0.00, '2026-12-07', '2026-12-11', 'NOT_STARTED',  50),
(8, 3, NULL, 3, 'Export SQL aggregation queries',  'Monthly summary queries per organization',  15.00,  0.00, '2026-12-08', '2026-12-18', 'NOT_STARTED', 100);

-- 8. SUB_TASKS
INSERT INTO SUB_TASK (id, task_id, assigned_user_id, required_skill_id, title, estimated_hours, actual_hours, start_date, end_date, status, allocation_percent) VALUES
                                                                                                                                                                    (1, 2, 4,    1, 'Auto-generate company email on register', 4.00, 5.50, '2026-11-26', '2026-12-02', 'COMPLETED',   100),
                                                                                                                                                                    (2, 2, 4,    2, 'Hook up login.html form error states',    6.00, 8.00, '2026-11-29', '2026-12-03', 'IN_PROGRESS', 100),
                                                                                                                                                                    (3, 4, 3,    2, 'Bottlenecks column card template',        6.00, 3.00, '2026-12-01', '2026-12-03', 'IN_PROGRESS', 100),
                                                                                                                                                                    (4, 4, 3,    2, 'Important dates deadline banner',         5.00, 1.00, '2026-12-02', '2026-12-05', 'IN_PROGRESS',  50),
                                                                                                                                                                    (5, 5, 2,    1, 'Calculate daily workload variance',       8.00, 2.00, '2026-12-02', '2026-12-06', 'IN_PROGRESS',  60),
                                                                                                                                                                    (6, 6, NULL, 1, 'Restrict /register/user to CEO role',  5.00, 0.00, '2026-12-05', '2026-12-08', 'NOT_STARTED', 100);