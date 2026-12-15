-- ============================================================================
-- CyberShield Knowledge-Base Seed Script (PostgreSQL)
-- Seeds reference roles, threat categories, expert rules, conditions,
-- conclusions, and recommendations without any personal user or assessment data.
-- Run after the Spring Boot application initializes the schema (ddl-auto=update).
-- ============================================================================

SET statement_timeout = 0;
SET lock_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;

-- Roles
INSERT INTO public.roles (id, name, description) VALUES (1, 'ADMIN', 'System administrator') ON CONFLICT DO NOTHING;
INSERT INTO public.roles (id, name, description) VALUES (2, 'USER', 'Registered CyberShield user') ON CONFLICT DO NOTHING;

-- Threat Categories
INSERT INTO public.threat_categories (id, code, name, description, is_active, created_at, updated_at) VALUES (1, 'PHISHING', 'Phishing Threats', 'Identifies suspicious emails, messages and attempts to steal sensitive information.', true, '2026-11-13 06:19:56.639948', '2026-11-13 06:19:56.639948') ON CONFLICT DO NOTHING;
INSERT INTO public.threat_categories (id, code, name, description, is_active, created_at, updated_at) VALUES (2, 'URL_THREAT', 'Suspicious Website and URL Threats', 'Evaluates suspicious website links and potentially unsafe URLs.', true, '2026-11-13 06:19:56.639948', '2026-11-13 06:19:56.639948') ON CONFLICT DO NOTHING;
INSERT INTO public.threat_categories (id, code, name, description, is_active, created_at, updated_at) VALUES (3, 'MALWARE', 'Malware Threats', 'Identifies possible malware indicators from reported file properties and device symptoms.', true, '2026-11-13 06:19:56.639948', '2026-11-13 06:19:56.639948') ON CONFLICT DO NOTHING;
INSERT INTO public.threat_categories (id, code, name, description, is_active, created_at, updated_at) VALUES (4, 'PASSWORD_SECURITY', 'Password Security', 'Evaluates password strength and common password weaknesses.', true, '2026-11-13 06:19:56.639948', '2026-11-13 06:19:56.639948') ON CONFLICT DO NOTHING;
INSERT INTO public.threat_categories (id, code, name, description, is_active, created_at, updated_at) VALUES (5, 'SOCIAL_ENGINEERING', 'Social Engineering Attacks', 'Cybersecurity threats involving manipulation, impersonation or deception to trick people into revealing sensitive information or taking unsafe actions.', true, '2026-11-13 23:10:37.925483', '2026-11-13 23:13:44.207772') ON CONFLICT DO NOTHING;
INSERT INTO public.threat_categories (id, code, name, description, is_active, created_at, updated_at) VALUES (6, 'TEST_SECURITY', 'Test Security', 'Testing automatic audit logging', false, '2026-11-14 11:48:53.52103', '2026-11-14 11:50:35.674911') ON CONFLICT DO NOTHING;

-- Knowledge Rules
INSERT INTO public.knowledge_rules (id, category_id, rule_code, name, description, priority, is_active, created_at, updated_at) VALUES (1, 1, 'PHISH-001', 'Unknown sender requesting password', 'Identifies a possible phishing message when an unknown sender requests a password.', 10, false, '2026-11-13 06:23:37.598513', '2026-11-14 11:59:24.15945') ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_rules (id, category_id, rule_code, name, description, priority, is_active, created_at, updated_at) VALUES (2, 1, 'PHISH-002', 'Urgent message requesting sensitive information', 'Identifies suspicious messages that combine urgent language with requests for sensitive information.', 8, true, '2026-11-13 06:23:37.598513', '2026-11-13 06:23:37.598513') ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_rules (id, category_id, rule_code, name, description, priority, is_active, created_at, updated_at) VALUES (3, 2, 'URL-001', 'HTTP website requesting sensitive information', 'Identifies a potentially unsafe connection when a website uses HTTP and requests sensitive information.', 9, true, '2026-11-13 06:23:37.598513', '2026-11-13 06:23:37.598513') ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_rules (id, category_id, rule_code, name, description, priority, is_active, created_at, updated_at) VALUES (4, 3, 'MAL-001', 'Executable file from an untrusted source', 'Identifies a suspicious file when an executable comes from an untrusted source.', 9, true, '2026-11-13 06:23:37.598513', '2026-11-13 06:23:37.598513') ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_rules (id, category_id, rule_code, name, description, priority, is_active, created_at, updated_at) VALUES (5, 4, 'PASS-001', 'Short and commonly used password', 'Identifies a weak password when it is shorter than 12 characters and is a commonly used password.', 8, true, '2026-11-13 06:23:37.598513', '2026-11-13 06:23:37.598513') ON CONFLICT DO NOTHING;
INSERT INTO public.knowledge_rules (id, category_id, rule_code, name, description, priority, is_active, created_at, updated_at) VALUES (6, 1, 'PHISH-003', 'Email requesting bank details', 'Identifies suspicious emails requesting bank account information.', 7, true, '2026-11-14 00:27:58.753741', '2026-11-14 00:27:58.753741') ON CONFLICT DO NOTHING;

-- Recommendations
INSERT INTO public.recommendations (id, code, title, description, action_steps, is_active, created_at, updated_at) VALUES (1, 'REC_PHISH_001', 'Avoid suspicious messages', 'A message may be attempting to obtain sensitive information.', 'Do not reply to the message. Do not share passwords or verification codes. Verify the sender through an independent official channel.', true, '2026-11-13 06:20:33.776163', '2026-11-14 12:04:58.311767') ON CONFLICT DO NOTHING;
INSERT INTO public.recommendations (id, code, title, description, action_steps, is_active, created_at, updated_at) VALUES (2, 'REC_URL_001', 'Verify website authenticity', 'The website or link has indicators that require further verification.', 'Do not enter sensitive information. Check the website address carefully and access the organisation through its official website.', true, '2026-11-13 06:20:33.776163', '2026-11-13 06:20:33.776163') ON CONFLICT DO NOTHING;
INSERT INTO public.recommendations (id, code, title, description, action_steps, is_active, created_at, updated_at) VALUES (3, 'REC_MAL_001', 'Investigate suspicious files', 'The reported file properties may indicate a potentially unsafe file.', 'Do not open the file. Scan it with reputable security software and obtain it only from a trusted source.', true, '2026-11-13 06:20:33.776163', '2026-11-13 06:20:33.776163') ON CONFLICT DO NOTHING;
INSERT INTO public.recommendations (id, code, title, description, action_steps, is_active, created_at, updated_at) VALUES (4, 'REC_PASS_001', 'Improve password security', 'The password characteristics indicate that a stronger password is needed.', 'Use a long, unique password or passphrase. Avoid common passwords and enable multi-factor authentication where available.', true, '2026-11-13 06:20:33.776163', '2026-11-13 06:20:33.776163') ON CONFLICT DO NOTHING;
INSERT INTO public.recommendations (id, code, title, description, action_steps, is_active, created_at, updated_at) VALUES (5, 'REC_ACCOUNT_001', 'Secure your online accounts', 'Protect online accounts against unauthorized access.', E'1. Use strong unique passwords.\n2. Enable multi-factor authentication.\n3. Review account login activity.', true, '2026-11-14 00:40:25.417886', '2026-11-14 00:40:25.417886') ON CONFLICT DO NOTHING;
INSERT INTO public.recommendations (id, code, title, description, action_steps, is_active, created_at, updated_at) VALUES (6, 'REC_TEST_001', 'Secure personal information', 'Protect sensitive personal information from unauthorized access.', 'Use strong passwords. Enable MFA. Avoid sharing sensitive information.', true, '2026-11-14 00:55:16.176176', '2026-11-14 00:55:16.176176') ON CONFLICT DO NOTHING;

-- Rule Conclusions
INSERT INTO public.rule_conclusions (id, rule_id, conclusion_type, conclusion_value, risk_level) VALUES (1, 1, 'THREAT', 'POSSIBLE_PHISHING', NULL) ON CONFLICT DO NOTHING;
INSERT INTO public.rule_conclusions (id, rule_id, conclusion_type, conclusion_value, risk_level) VALUES (2, 1, 'RISK_LEVEL', 'HIGH', 'HIGH') ON CONFLICT DO NOTHING;
INSERT INTO public.rule_conclusions (id, rule_id, conclusion_type, conclusion_value, risk_level) VALUES (3, 2, 'THREAT', 'SUSPICIOUS_MESSAGE', NULL) ON CONFLICT DO NOTHING;
INSERT INTO public.rule_conclusions (id, rule_id, conclusion_type, conclusion_value, risk_level) VALUES (4, 2, 'RISK_LEVEL', 'MEDIUM', 'MEDIUM') ON CONFLICT DO NOTHING;
INSERT INTO public.rule_conclusions (id, rule_id, conclusion_type, conclusion_value, risk_level) VALUES (5, 3, 'THREAT', 'UNSAFE_CONNECTION_RISK', NULL) ON CONFLICT DO NOTHING;
INSERT INTO public.rule_conclusions (id, rule_id, conclusion_type, conclusion_value, risk_level) VALUES (6, 3, 'RISK_LEVEL', 'MEDIUM', 'MEDIUM') ON CONFLICT DO NOTHING;
INSERT INTO public.rule_conclusions (id, rule_id, conclusion_type, conclusion_value, risk_level) VALUES (7, 4, 'THREAT', 'SUSPICIOUS_FILE', NULL) ON CONFLICT DO NOTHING;
INSERT INTO public.rule_conclusions (id, rule_id, conclusion_type, conclusion_value, risk_level) VALUES (8, 4, 'RISK_LEVEL', 'HIGH', 'HIGH') ON CONFLICT DO NOTHING;
INSERT INTO public.rule_conclusions (id, rule_id, conclusion_type, conclusion_value, risk_level) VALUES (9, 5, 'THREAT', 'WEAK_PASSWORD', NULL) ON CONFLICT DO NOTHING;
INSERT INTO public.rule_conclusions (id, rule_id, conclusion_type, conclusion_value, risk_level) VALUES (10, 5, 'RISK_LEVEL', 'HIGH', 'HIGH') ON CONFLICT DO NOTHING;
INSERT INTO public.rule_conclusions (id, rule_id, conclusion_type, conclusion_value, risk_level) VALUES (11, 6, 'THREAT', 'SUSPICIOUS_BANK_REQUEST', NULL) ON CONFLICT DO NOTHING;
INSERT INTO public.rule_conclusions (id, rule_id, conclusion_type, conclusion_value, risk_level) VALUES (12, 6, 'RISK_LEVEL', 'SUSPICIOUS_BANK_REQUEST', 'HIGH') ON CONFLICT DO NOTHING;

-- Rule Conditions
INSERT INTO public.rule_conditions (id, rule_id, condition_group, fact_key, operator, expected_value) VALUES (1, 1, 1, 'unknown_sender', 'EQUALS', 'true') ON CONFLICT DO NOTHING;
INSERT INTO public.rule_conditions (id, rule_id, condition_group, fact_key, operator, expected_value) VALUES (2, 1, 1, 'requests_password', 'EQUALS', 'true') ON CONFLICT DO NOTHING;
INSERT INTO public.rule_conditions (id, rule_id, condition_group, fact_key, operator, expected_value) VALUES (3, 2, 1, 'urgent_language', 'EQUALS', 'true') ON CONFLICT DO NOTHING;
INSERT INTO public.rule_conditions (id, rule_id, condition_group, fact_key, operator, expected_value) VALUES (4, 2, 1, 'requests_sensitive_information', 'EQUALS', 'true') ON CONFLICT DO NOTHING;
INSERT INTO public.rule_conditions (id, rule_id, condition_group, fact_key, operator, expected_value) VALUES (5, 3, 1, 'uses_http', 'EQUALS', 'true') ON CONFLICT DO NOTHING;
INSERT INTO public.rule_conditions (id, rule_id, condition_group, fact_key, operator, expected_value) VALUES (6, 3, 1, 'requests_sensitive_information', 'EQUALS', 'true') ON CONFLICT DO NOTHING;
INSERT INTO public.rule_conditions (id, rule_id, condition_group, fact_key, operator, expected_value) VALUES (7, 4, 1, 'file_from_untrusted_source', 'EQUALS', 'true') ON CONFLICT DO NOTHING;
INSERT INTO public.rule_conditions (id, rule_id, condition_group, fact_key, operator, expected_value) VALUES (8, 4, 1, 'executable_file', 'EQUALS', 'true') ON CONFLICT DO NOTHING;
INSERT INTO public.rule_conditions (id, rule_id, condition_group, fact_key, operator, expected_value) VALUES (9, 5, 1, 'password_length', 'LESS_THAN', '12') ON CONFLICT DO NOTHING;
INSERT INTO public.rule_conditions (id, rule_id, condition_group, fact_key, operator, expected_value) VALUES (10, 5, 1, 'password_is_common', 'EQUALS', 'true') ON CONFLICT DO NOTHING;
INSERT INTO public.rule_conditions (id, rule_id, condition_group, fact_key, operator, expected_value) VALUES (11, 6, 1, 'unknown_sender', 'EQUALS', 'true') ON CONFLICT DO NOTHING;
INSERT INTO public.rule_conditions (id, rule_id, condition_group, fact_key, operator, expected_value) VALUES (12, 6, 1, 'requests_bank_details', 'EQUALS', 'true') ON CONFLICT DO NOTHING;

-- Rule Recommendations
INSERT INTO public.rule_recommendations (rule_id, recommendation_id) VALUES (1, 1) ON CONFLICT DO NOTHING;
INSERT INTO public.rule_recommendations (rule_id, recommendation_id) VALUES (2, 1) ON CONFLICT DO NOTHING;
INSERT INTO public.rule_recommendations (rule_id, recommendation_id) VALUES (3, 2) ON CONFLICT DO NOTHING;
INSERT INTO public.rule_recommendations (rule_id, recommendation_id) VALUES (4, 3) ON CONFLICT DO NOTHING;
INSERT INTO public.rule_recommendations (rule_id, recommendation_id) VALUES (5, 4) ON CONFLICT DO NOTHING;
INSERT INTO public.rule_recommendations (rule_id, recommendation_id) VALUES (6, 1) ON CONFLICT DO NOTHING;

-- Sync Identity Sequences
SELECT pg_catalog.setval('public.roles_id_seq', (SELECT COALESCE(MAX(id), 1) FROM public.roles), true);
SELECT pg_catalog.setval('public.threat_categories_id_seq', (SELECT COALESCE(MAX(id), 1) FROM public.threat_categories), true);
SELECT pg_catalog.setval('public.knowledge_rules_id_seq', (SELECT COALESCE(MAX(id), 1) FROM public.knowledge_rules), true);
SELECT pg_catalog.setval('public.recommendations_id_seq', (SELECT COALESCE(MAX(id), 1) FROM public.recommendations), true);
SELECT pg_catalog.setval('public.rule_conclusions_id_seq', (SELECT COALESCE(MAX(id), 1) FROM public.rule_conclusions), true);
SELECT pg_catalog.setval('public.rule_conditions_id_seq', (SELECT COALESCE(MAX(id), 1) FROM public.rule_conditions), true);
