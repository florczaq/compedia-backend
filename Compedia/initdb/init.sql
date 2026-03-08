--
-- PostgreSQL database dump
--

\restrict 8s2mDCcGKFJts1qO6DdQyT7Tlebu7tLAIann4blh2GU5ubjV1rFmAp7qsdHWmUs

-- Dumped from database version 18.1 (Debian 18.1-1.pgdg13+2)
-- Dumped by pg_dump version 18.1

-- Started on 2026-01-07 22:00:30 UTC

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

-- TOC entry 3521 (class 1262 OID 16384)
-- Name: compedia_db; Type: DATABASE; Schema: -; Owner: compedia_server
--

ALTER DATABASE compedia_db OWNER TO compedia_server;

\unrestrict 8s2mDCcGKFJts1qO6DdQyT7Tlebu7tLAIann4blh2GU5ubjV1rFmAp7qsdHWmUs
\connect compedia_db
\restrict 8s2mDCcGKFJts1qO6DdQyT7Tlebu7tLAIann4blh2GU5ubjV1rFmAp7qsdHWmUs

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

--
-- TOC entry 5 (class 2615 OID 16389)
-- Name: articles_schema; Type: SCHEMA; Schema: -; Owner: compedia_server
--

CREATE SCHEMA articles_schema;


ALTER SCHEMA articles_schema OWNER TO compedia_server;

--
-- TOC entry 6 (class 2615 OID 16390)
-- Name: chat_schema; Type: SCHEMA; Schema: -; Owner: compedia_server
--

CREATE SCHEMA chat_schema;


ALTER SCHEMA chat_schema OWNER TO compedia_server;

SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- TOC entry 220 (class 1259 OID 16391)
-- Name: articles; Type: TABLE; Schema: articles_schema; Owner: compedia_server
--

CREATE TABLE articles_schema.articles (
    id character varying(6) NOT NULL,
    title character varying(200) NOT NULL,
    content text NOT NULL,
    date_posted timestamp with time zone DEFAULT now() NOT NULL,
    author_id character varying(36),
    complexity character varying(100) NOT NULL,
    subject_id integer
);


ALTER TABLE articles_schema.articles OWNER TO compedia_server;

--
-- TOC entry 222 (class 1259 OID 16417)
-- Name: articles_assets; Type: TABLE; Schema: articles_schema; Owner: compedia_server
--

CREATE TABLE articles_schema.articles_assets (
    name character varying(255) DEFAULT 'image'::character varying NOT NULL,
    id character varying(36) CONSTRAINT articles_assets_path_not_null NOT NULL,
    article_id character varying(6) NOT NULL
);


ALTER TABLE articles_schema.articles_assets OWNER TO compedia_server;

--
-- TOC entry 223 (class 1259 OID 16428)
-- Name: articles_comments; Type: TABLE; Schema: articles_schema; Owner: compedia_server
--

CREATE TABLE articles_schema.articles_comments (
    id integer CONSTRAINT article_comments_id_not_null NOT NULL,
    content text CONSTRAINT article_comments_content_not_null NOT NULL,
    user_id character varying(36),
    date_posted timestamp with time zone DEFAULT now() CONSTRAINT article_comments_date_posted_not_null NOT NULL,
    article_id character varying(6) CONSTRAINT article_comments_article_id_not_null NOT NULL,
    edited_at timestamp with time zone
);


ALTER TABLE articles_schema.articles_comments OWNER TO compedia_server;

--
-- TOC entry 229 (class 1259 OID 16529)
-- Name: articles_comments_id_seq; Type: SEQUENCE; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE articles_schema.articles_comments ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME articles_schema.articles_comments_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 225 (class 1259 OID 16452)
-- Name: articles_ratings; Type: TABLE; Schema: articles_schema; Owner: compedia_server
--

CREATE TABLE articles_schema.articles_ratings (
    id integer NOT NULL,
    user_id character varying(36) NOT NULL,
    positive boolean NOT NULL,
    article_id character varying(6) NOT NULL
);


ALTER TABLE articles_schema.articles_ratings OWNER TO compedia_server;

--
-- TOC entry 230 (class 1259 OID 16531)
-- Name: articles_ratings_id_seq; Type: SEQUENCE; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE articles_schema.articles_ratings ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME articles_schema.articles_ratings_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 226 (class 1259 OID 16468)
-- Name: comments_ratings; Type: TABLE; Schema: articles_schema; Owner: compedia_server
--

CREATE TABLE articles_schema.comments_ratings (
    id integer NOT NULL,
    user_id character varying(36) NOT NULL,
    positive boolean NOT NULL,
    comment_id integer NOT NULL
);


ALTER TABLE articles_schema.comments_ratings OWNER TO compedia_server;

--
-- TOC entry 231 (class 1259 OID 16532)
-- Name: comments_ratings_id_seq; Type: SEQUENCE; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE articles_schema.comments_ratings ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME articles_schema.comments_ratings_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 221 (class 1259 OID 16404)
-- Name: subjects; Type: TABLE; Schema: articles_schema; Owner: compedia_server
--

CREATE TABLE articles_schema.subjects (
    id integer CONSTRAINT "Subject_id_not_null" NOT NULL,
    name character varying(255) CONSTRAINT "Subject_name_not_null" NOT NULL
);


ALTER TABLE articles_schema.subjects OWNER TO compedia_server;

--
-- TOC entry 228 (class 1259 OID 16528)
-- Name: subjects_id_seq; Type: SEQUENCE; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE articles_schema.subjects ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME articles_schema.subjects_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 224 (class 1259 OID 16441)
-- Name: users; Type: TABLE; Schema: articles_schema; Owner: compedia_server
--

CREATE TABLE articles_schema.users (
    id character varying(36) NOT NULL,
    name character varying(200) NOT NULL,
    email character varying(200) NOT NULL,
    role character varying(200) NOT NULL,
    password character varying(255) NOT NULL
);


ALTER TABLE articles_schema.users OWNER TO compedia_server;

--
-- TOC entry 227 (class 1259 OID 16476)
-- Name: chat_messages; Type: TABLE; Schema: chat_schema; Owner: compedia_server
--

CREATE TABLE chat_schema.chat_messages (
    id bigint NOT NULL,
    session_id character varying(73) NOT NULL,
    sender_id character varying(36) NOT NULL,
    content text NOT NULL,
    date_sent timestamp with time zone DEFAULT now() NOT NULL
);


ALTER TABLE chat_schema.chat_messages OWNER TO compedia_server;

--
-- TOC entry 232 (class 1259 OID 16592)
-- Name: chat_messages_id_seq; Type: SEQUENCE; Schema: chat_schema; Owner: compedia_server
--

ALTER TABLE chat_schema.chat_messages ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME chat_schema.chat_messages_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 3503 (class 0 OID 16391)
-- Dependencies: 220
-- Data for Name: articles; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

INSERT INTO articles_schema.articles VALUES ('AHSGAW', 'TEST ARTICLE', '

Lorem ipsum dolor sit amet, consectetur adipiscing elit. Ut in ligula tellus. Etiam gravida sem in felis pharetra, in facilisis sem bibendum. Duis a volutpat enim. Duis suscipit volutpat orci. Phasellus ut ipsum elit. Cras vel lorem aliquam, faucibus erat vitae, tempor libero. Aliquam sed nisi et lorem varius pulvinar vel eu turpis. Curabitur quam eros, aliquam nec lacus eget, laoreet gravida massa. Praesent eros neque, auctor in aliquam at, varius non augue. Vivamus congue turpis sed diam posuere, vitae tempor dui finibus. Maecenas ullamcorper porttitor lorem non imperdiet. Sed varius ultricies odio eget tincidunt.

Praesent venenatis tempus ipsum sit amet molestie. Phasellus posuere et est sed vehicula. Donec posuere placerat mauris, eget bibendum nisl commodo eget. Fusce consequat urna sapien, vel maximus justo ullamcorper in. Praesent ut urna molestie urna viverra blandit id ac justo. Donec rhoncus purus in viverra pretium. Aliquam ut tincidunt sapien. Maecenas lacinia venenatis leo. Morbi et quam ligula.

Mauris ac viverra risus. Nam interdum enim sem. Aliquam placerat eu felis eu eleifend. Donec tincidunt nec ligula et laoreet. Sed auctor eros malesuada justo consequat maximus. Maecenas venenatis dapibus elit, eu porttitor elit. Mauris aliquet arcu nec justo sagittis, vitae vestibulum leo porta. Curabitur nec est et dolor tempus tempor sed ut diam. In ut purus ipsum. Donec mauris metus, euismod sed augue eu, elementum vehicula velit. Vestibulum ante ipsum primis in faucibus orci luctus et ultrices posuere cubilia curae; Proin facilisis urna eget maximus ultricies. Sed sagittis lacinia mi ac tristique. Duis varius ipsum augue, eget pretium leo rutrum et.

Maecenas at mi felis. Proin dignissim arcu ut erat accumsan dapibus. Quisque nisl elit, tempus in nibh vitae, fringilla vulputate magna. In a tellus sodales, scelerisque dolor id, tincidunt arcu. Vivamus at mi ex. Nullam a dolor vel est maximus egestas accumsan sed velit. Vestibulum lacinia nec turpis at sollicitudin. Aliquam in sollicitudin quam. Maecenas eget lectus et orci efficitur tempor.

Nunc vitae vestibulum arcu, eget maximus risus. Fusce ut sapien sit amet justo pharetra mattis. Curabitur maximus molestie lectus et auctor. Aenean molestie orci at est ornare, eget cursus sem pellentesque. Praesent commodo viverra lacus id sagittis. Vestibulum quis tellus et tellus commodo porttitor in ut justo. Interdum et malesuada fames ac ante ipsum primis in faucibus. Phasellus et tristique enim. In nec tellus nulla. Donec non lacinia diam. Nam fringilla sodales leo at vulputate. Curabitur aliquam lectus et dolor efficitur, eget porttitor tellus placerat. Pellentesque non nulla ut risus gravida hendrerit eu et ex. Proin est turpis, luctus vitae eros id, posuere posuere dui. In porttitor erat massa, eu condimentum est pulvinar eu. ', '2025-12-16 19:03:50.370949+00', 'f399e25a-c5ff-4fe6-b3a7-2205813e8614', 'SIMPLE', 1) ON CONFLICT DO NOTHING;
INSERT INTO articles_schema.articles VALUES ('JIfTw6', 'THIS IS EDITED CONTENT', 'THIS IS EDITED CONTENT', '2025-12-22 16:30:43.950075+00', 'f399e25a-c5ff-4fe6-b3a7-2205813e8614', 'INTERMEDIATE', 1) ON CONFLICT DO NOTHING;


--
-- TOC entry 3505 (class 0 OID 16417)
-- Dependencies: 222
-- Data for Name: articles_assets; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

INSERT INTO articles_schema.articles_assets OVERRIDING SYSTEM VALUE VALUES ('image1', '1c7e8df2-8d48-4768-b2f5-1bde3bc2fec7', 'AHSGAW') ON CONFLICT DO NOTHING;
INSERT INTO articles_schema.articles_assets OVERRIDING SYSTEM VALUE VALUES ('image_test', 'aafd5513-5edd-4acb-95ab-35624dd8f3af', 'AHSGAW') ON CONFLICT DO NOTHING;


--
-- TOC entry 3506 (class 0 OID 16428)
-- Dependencies: 223
-- Data for Name: articles_comments; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

INSERT INTO articles_schema.articles_comments OVERRIDING SYSTEM VALUE VALUES (2, 'Test 2', 'f399e25a-c5ff-4fe6-b3a7-2205813e8614', '2025-12-20 15:42:35.894816+00', 'AHSGAW', NULL) ON CONFLICT DO NOTHING;
INSERT INTO articles_schema.articles_comments OVERRIDING SYSTEM VALUE VALUES (4, 'TEST COMMENT ', 'f399e25a-c5ff-4fe6-b3a7-2205813e8614', '2025-12-22 19:29:31.393452+00', 'AHSGAW', NULL) ON CONFLICT DO NOTHING;
INSERT INTO articles_schema.articles_comments OVERRIDING SYSTEM VALUE VALUES (5, 'TEST COMMENT ', 'f399e25a-c5ff-4fe6-b3a7-2205813e8614', '2025-12-22 19:29:33.638949+00', 'AHSGAW', NULL) ON CONFLICT DO NOTHING;
INSERT INTO articles_schema.articles_comments OVERRIDING SYSTEM VALUE VALUES (6, 'TEST COMMENT ', 'f399e25a-c5ff-4fe6-b3a7-2205813e8614', '2025-12-22 19:29:34.630783+00', 'AHSGAW', NULL) ON CONFLICT DO NOTHING;
INSERT INTO articles_schema.articles_comments OVERRIDING SYSTEM VALUE VALUES (1, 'Test 1 - EDITED', 'f399e25a-c5ff-4fe6-b3a7-2205813e8614', '2025-12-20 15:42:30.353245+00', 'AHSGAW', '2025-12-27 12:46:01.101258+00') ON CONFLICT DO NOTHING;


--
-- TOC entry 3508 (class 0 OID 16452)
-- Dependencies: 225
-- Data for Name: articles_ratings; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

INSERT INTO articles_schema.articles_ratings OVERRIDING SYSTEM VALUE VALUES (1, 'f399e25a-c5ff-4fe6-b3a7-2205813e8614', true, 'AHSGAW') ON CONFLICT DO NOTHING;
INSERT INTO articles_schema.articles_ratings OVERRIDING SYSTEM VALUE VALUES (2, 'f399e25a-c5ff-4fe6-b3a7-2205813e8614', true, 'AHSGAW') ON CONFLICT DO NOTHING;
INSERT INTO articles_schema.articles_ratings OVERRIDING SYSTEM VALUE VALUES (3, 'f399e25a-c5ff-4fe6-b3a7-2205813e8614', true, 'AHSGAW') ON CONFLICT DO NOTHING;
INSERT INTO articles_schema.articles_ratings OVERRIDING SYSTEM VALUE VALUES (4, 'f399e25a-c5ff-4fe6-b3a7-2205813e8614', true, 'AHSGAW') ON CONFLICT DO NOTHING;
INSERT INTO articles_schema.articles_ratings OVERRIDING SYSTEM VALUE VALUES (5, 'f399e25a-c5ff-4fe6-b3a7-2205813e8614', true, 'AHSGAW') ON CONFLICT DO NOTHING;
INSERT INTO articles_schema.articles_ratings OVERRIDING SYSTEM VALUE VALUES (6, 'f399e25a-c5ff-4fe6-b3a7-2205813e8614', true, 'AHSGAW') ON CONFLICT DO NOTHING;
INSERT INTO articles_schema.articles_ratings OVERRIDING SYSTEM VALUE VALUES (7, 'f399e25a-c5ff-4fe6-b3a7-2205813e8614', true, 'AHSGAW') ON CONFLICT DO NOTHING;
INSERT INTO articles_schema.articles_ratings OVERRIDING SYSTEM VALUE VALUES (8, 'f399e25a-c5ff-4fe6-b3a7-2205813e8614', true, 'AHSGAW') ON CONFLICT DO NOTHING;
INSERT INTO articles_schema.articles_ratings OVERRIDING SYSTEM VALUE VALUES (9, 'f399e25a-c5ff-4fe6-b3a7-2205813e8614', true, 'AHSGAW') ON CONFLICT DO NOTHING;
INSERT INTO articles_schema.articles_ratings OVERRIDING SYSTEM VALUE VALUES (10, 'f399e25a-c5ff-4fe6-b3a7-2205813e8614', false, 'AHSGAW') ON CONFLICT DO NOTHING;
INSERT INTO articles_schema.articles_ratings OVERRIDING SYSTEM VALUE VALUES (11, 'f399e25a-c5ff-4fe6-b3a7-2205813e8614', false, 'AHSGAW') ON CONFLICT DO NOTHING;
INSERT INTO articles_schema.articles_ratings OVERRIDING SYSTEM VALUE VALUES (12, 'f399e25a-c5ff-4fe6-b3a7-2205813e8614', false, 'AHSGAW') ON CONFLICT DO NOTHING;


--
-- TOC entry 3509 (class 0 OID 16468)
-- Dependencies: 226
-- Data for Name: comments_ratings; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--



--
-- TOC entry 3504 (class 0 OID 16404)
-- Dependencies: 221
-- Data for Name: subjects; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

INSERT INTO articles_schema.subjects OVERRIDING SYSTEM VALUE VALUES (1, 'test') ON CONFLICT DO NOTHING;


--
-- TOC entry 3507 (class 0 OID 16441)
-- Dependencies: 224
-- Data for Name: users; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

INSERT INTO articles_schema.users VALUES ('f399e25a-c5ff-4fe6-b3a7-2205813e8614', 'Test user', 'foo@bar.foo', 'STUDENT', 'test') ON CONFLICT DO NOTHING;
INSERT INTO articles_schema.users VALUES ('24d127b7-1556-48ec-9850-c2eb2c1d775d', 'U1', 'a@b.c', 'STUDENT', 'test') ON CONFLICT DO NOTHING;
INSERT INTO articles_schema.users VALUES ('e6df5417-c23d-48a0-b202-24c00e4c6dfe', 'U2', 'a@b.c', 'STUDENT', 'test') ON CONFLICT DO NOTHING;
INSERT INTO articles_schema.users VALUES ('94de8759-b150-4e15-af82-9ac096b1dc8a', 'U3', 'a@b.c', 'STUDENT', 'test') ON CONFLICT DO NOTHING;


--
-- TOC entry 3510 (class 0 OID 16476)
-- Dependencies: 227
-- Data for Name: chat_messages; Type: TABLE DATA; Schema: chat_schema; Owner: compedia_server
--

INSERT INTO chat_schema.chat_messages OVERRIDING SYSTEM VALUE VALUES (1, '24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe', '24d127b7-1556-48ec-9850-c2eb2c1d775d', 'CONTENT OF MESSAGE', '2025-12-29 21:31:17.813666+00') ON CONFLICT DO NOTHING;
INSERT INTO chat_schema.chat_messages OVERRIDING SYSTEM VALUE VALUES (2, '24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe', '24d127b7-1556-48ec-9850-c2eb2c1d775d', 'CONTENT OF MESSAGE', '2025-12-29 21:31:22.19391+00') ON CONFLICT DO NOTHING;
INSERT INTO chat_schema.chat_messages OVERRIDING SYSTEM VALUE VALUES (3, '24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe', '24d127b7-1556-48ec-9850-c2eb2c1d775d', 'CONTENT OF MESSAGE', '2025-12-29 21:31:22.653117+00') ON CONFLICT DO NOTHING;
INSERT INTO chat_schema.chat_messages OVERRIDING SYSTEM VALUE VALUES (4, '24d127b7-1556-48ec-9850-c2eb2c1d775d_94de8759-b150-4e15-af82-9ac096b1dc8a', '24d127b7-1556-48ec-9850-c2eb2c1d775d', 'CONTENT OF MESSAGE', '2025-12-29 21:31:38.47947+00') ON CONFLICT DO NOTHING;
INSERT INTO chat_schema.chat_messages OVERRIDING SYSTEM VALUE VALUES (5, '24d127b7-1556-48ec-9850-c2eb2c1d775d_94de8759-b150-4e15-af82-9ac096b1dc8a', '24d127b7-1556-48ec-9850-c2eb2c1d775d', 'CONTENT OF MESSAGE', '2025-12-29 21:31:38.956767+00') ON CONFLICT DO NOTHING;
INSERT INTO chat_schema.chat_messages OVERRIDING SYSTEM VALUE VALUES (6, '24d127b7-1556-48ec-9850-c2eb2c1d775d_94de8759-b150-4e15-af82-9ac096b1dc8a', '24d127b7-1556-48ec-9850-c2eb2c1d775d', 'CONTENT OF MESSAGE', '2025-12-29 21:31:39.460392+00') ON CONFLICT DO NOTHING;
INSERT INTO chat_schema.chat_messages OVERRIDING SYSTEM VALUE VALUES (7, '24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe', '24d127b7-1556-48ec-9850-c2eb2c1d775d', 'THIS IS SENT FROM WEBSITE', '2025-12-29 22:05:37.300263+00') ON CONFLICT DO NOTHING;
INSERT INTO chat_schema.chat_messages OVERRIDING SYSTEM VALUE VALUES (8, '24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe', '24d127b7-1556-48ec-9850-c2eb2c1d775d', 'a', '2025-12-29 22:06:05.07622+00') ON CONFLICT DO NOTHING;
INSERT INTO chat_schema.chat_messages OVERRIDING SYSTEM VALUE VALUES (9, '24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe', '24d127b7-1556-48ec-9850-c2eb2c1d775d', 'aa', '2025-12-29 22:06:33.449796+00') ON CONFLICT DO NOTHING;
INSERT INTO chat_schema.chat_messages OVERRIDING SYSTEM VALUE VALUES (10, '24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe', 'e6df5417-c23d-48a0-b202-24c00e4c6dfe', 'a', '2025-12-29 22:07:11.665353+00') ON CONFLICT DO NOTHING;
INSERT INTO chat_schema.chat_messages OVERRIDING SYSTEM VALUE VALUES (11, '24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe', '24d127b7-1556-48ec-9850-c2eb2c1d775d', 'TEST MESSAGE', '2025-12-29 22:11:33.186708+00') ON CONFLICT DO NOTHING;
INSERT INTO chat_schema.chat_messages OVERRIDING SYSTEM VALUE VALUES (12, '24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe', '24d127b7-1556-48ec-9850-c2eb2c1d775d', 'TEST MESSAGE SENT FROM USER 1', '2025-12-29 22:12:18.397697+00') ON CONFLICT DO NOTHING;
INSERT INTO chat_schema.chat_messages OVERRIDING SYSTEM VALUE VALUES (13, '24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe', 'e6df5417-c23d-48a0-b202-24c00e4c6dfe', 'WORKING', '2025-12-29 22:12:25.365776+00') ON CONFLICT DO NOTHING;
INSERT INTO chat_schema.chat_messages OVERRIDING SYSTEM VALUE VALUES (14, '24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe', '24d127b7-1556-48ec-9850-c2eb2c1d775d', 'bbbb', '2025-12-29 22:15:21.660734+00') ON CONFLICT DO NOTHING;
INSERT INTO chat_schema.chat_messages OVERRIDING SYSTEM VALUE VALUES (15, '24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe', 'e6df5417-c23d-48a0-b202-24c00e4c6dfe', 'lllll', '2025-12-29 22:15:30.488504+00') ON CONFLICT DO NOTHING;


--
-- TOC entry 3522 (class 0 OID 0)
-- Dependencies: 229
-- Name: articles_comments_id_seq; Type: SEQUENCE SET; Schema: articles_schema; Owner: compedia_server
--

SELECT pg_catalog.setval('articles_schema.articles_comments_id_seq', 7, true);


--
-- TOC entry 3523 (class 0 OID 0)
-- Dependencies: 230
-- Name: articles_ratings_id_seq; Type: SEQUENCE SET; Schema: articles_schema; Owner: compedia_server
--

SELECT pg_catalog.setval('articles_schema.articles_ratings_id_seq', 12, true);


--
-- TOC entry 3524 (class 0 OID 0)
-- Dependencies: 231
-- Name: comments_ratings_id_seq; Type: SEQUENCE SET; Schema: articles_schema; Owner: compedia_server
--

SELECT pg_catalog.setval('articles_schema.comments_ratings_id_seq', 1, false);


--
-- TOC entry 3525 (class 0 OID 0)
-- Dependencies: 228
-- Name: subjects_id_seq; Type: SEQUENCE SET; Schema: articles_schema; Owner: compedia_server
--

SELECT pg_catalog.setval('articles_schema.subjects_id_seq', 1, true);


--
-- TOC entry 3526 (class 0 OID 0)
-- Dependencies: 232
-- Name: chat_messages_id_seq; Type: SEQUENCE SET; Schema: chat_schema; Owner: compedia_server
--

SELECT pg_catalog.setval('chat_schema.chat_messages_id_seq', 15, true);


--
-- TOC entry 3330 (class 2606 OID 16410)
-- Name: subjects Subject_pkey; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.subjects
    ADD CONSTRAINT "Subject_pkey" PRIMARY KEY (id);


--
-- TOC entry 3336 (class 2606 OID 16440)
-- Name: articles_comments article_comments_pkey; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles_comments
    ADD CONSTRAINT article_comments_pkey PRIMARY KEY (id);


--
-- TOC entry 3334 (class 2606 OID 16539)
-- Name: articles_assets articles_assets_pkey; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles_assets
    ADD CONSTRAINT articles_assets_pkey PRIMARY KEY (id);


--
-- TOC entry 3327 (class 2606 OID 16400)
-- Name: articles articles_pkey; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles
    ADD CONSTRAINT articles_pkey PRIMARY KEY (id);


--
-- TOC entry 3340 (class 2606 OID 16459)
-- Name: articles_ratings articles_ratings_pkey; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles_ratings
    ADD CONSTRAINT articles_ratings_pkey PRIMARY KEY (id);


--
-- TOC entry 3343 (class 2606 OID 16475)
-- Name: comments_ratings comments_ratings_pkey; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.comments_ratings
    ADD CONSTRAINT comments_ratings_pkey PRIMARY KEY (id);


--
-- TOC entry 3332 (class 2606 OID 16591)
-- Name: subjects uq_name; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.subjects
    ADD CONSTRAINT uq_name UNIQUE (name);


--
-- TOC entry 3338 (class 2606 OID 16450)
-- Name: users users_pkey; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.users
    ADD CONSTRAINT users_pkey PRIMARY KEY (id);


--
-- TOC entry 3346 (class 2606 OID 16488)
-- Name: chat_messages chat_messages_pkey; Type: CONSTRAINT; Schema: chat_schema; Owner: compedia_server
--

ALTER TABLE ONLY chat_schema.chat_messages
    ADD CONSTRAINT chat_messages_pkey PRIMARY KEY (id);


--
-- TOC entry 3328 (class 1259 OID 16495)
-- Name: fki_fk_author_id; Type: INDEX; Schema: articles_schema; Owner: compedia_server
--

CREATE INDEX fki_fk_author_id ON articles_schema.articles USING btree (author_id);


--
-- TOC entry 3344 (class 1259 OID 16511)
-- Name: fki_fk_comment_id; Type: INDEX; Schema: articles_schema; Owner: compedia_server
--

CREATE INDEX fki_fk_comment_id ON articles_schema.comments_ratings USING btree (comment_id);


--
-- TOC entry 3341 (class 1259 OID 16517)
-- Name: fki_fk_user_id; Type: INDEX; Schema: articles_schema; Owner: compedia_server
--

CREATE INDEX fki_fk_user_id ON articles_schema.articles_ratings USING btree (user_id);


--
-- TOC entry 3351 (class 2606 OID 16540)
-- Name: articles_comments fk_article_id; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles_comments
    ADD CONSTRAINT fk_article_id FOREIGN KEY (article_id) REFERENCES articles_schema.articles(id) MATCH FULL ON UPDATE CASCADE ON DELETE CASCADE NOT VALID;


--
-- TOC entry 3353 (class 2606 OID 16575)
-- Name: articles_ratings fk_article_id; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles_ratings
    ADD CONSTRAINT fk_article_id FOREIGN KEY (article_id) REFERENCES articles_schema.articles(id) MATCH FULL ON UPDATE CASCADE ON DELETE CASCADE NOT VALID;


--
-- TOC entry 3350 (class 2606 OID 16565)
-- Name: articles_assets fk_article_id2; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles_assets
    ADD CONSTRAINT fk_article_id2 FOREIGN KEY (article_id) REFERENCES articles_schema.articles(id) MATCH FULL ON UPDATE CASCADE ON DELETE CASCADE NOT VALID;


--
-- TOC entry 3347 (class 2606 OID 16555)
-- Name: articles fk_author_id2; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles
    ADD CONSTRAINT fk_author_id2 FOREIGN KEY (author_id) REFERENCES articles_schema.users(id) MATCH FULL ON UPDATE CASCADE ON DELETE SET NULL NOT VALID;


--
-- TOC entry 3355 (class 2606 OID 16545)
-- Name: comments_ratings fk_comment_id2; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.comments_ratings
    ADD CONSTRAINT fk_comment_id2 FOREIGN KEY (comment_id) REFERENCES articles_schema.articles_comments(id) MATCH FULL ON UPDATE CASCADE ON DELETE CASCADE NOT VALID;


--
-- TOC entry 3348 (class 2606 OID 16496)
-- Name: articles fk_subject_id; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles
    ADD CONSTRAINT fk_subject_id FOREIGN KEY (subject_id) REFERENCES articles_schema.subjects(id) NOT VALID;


--
-- TOC entry 3349 (class 2606 OID 16560)
-- Name: articles fk_subject_id2; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles
    ADD CONSTRAINT fk_subject_id2 FOREIGN KEY (subject_id) REFERENCES articles_schema.subjects(id) MATCH FULL ON UPDATE CASCADE ON DELETE SET NULL NOT VALID;


--
-- TOC entry 3352 (class 2606 OID 16570)
-- Name: articles_comments fk_user_id; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles_comments
    ADD CONSTRAINT fk_user_id FOREIGN KEY (user_id) REFERENCES articles_schema.users(id) MATCH FULL ON UPDATE CASCADE ON DELETE SET NULL NOT VALID;


--
-- TOC entry 3354 (class 2606 OID 16580)
-- Name: articles_ratings fk_user_id; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles_ratings
    ADD CONSTRAINT fk_user_id FOREIGN KEY (user_id) REFERENCES articles_schema.users(id) MATCH FULL ON UPDATE CASCADE ON DELETE SET NULL NOT VALID;


-- Completed on 2026-01-07 22:00:30 UTC

--
-- PostgreSQL database dump complete
--

\unrestrict 8s2mDCcGKFJts1qO6DdQyT7Tlebu7tLAIann4blh2GU5ubjV1rFmAp7qsdHWmUs

