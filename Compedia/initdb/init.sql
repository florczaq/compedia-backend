--
-- PostgreSQL database dump
--

\restrict VLUTs8nxxZaTFDk4xwP1adXJkY4fs1HUpp1WaeWBp54BDSaSZuThC02ajuuad5r

-- Dumped from database version 15.15 (Debian 15.15-1.pgdg13+1)
-- Dumped by pg_dump version 15.15

-- Started on 2026-03-10 19:11:57 UTC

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
-- TOC entry 6 (class 2615 OID 16385)
-- Name: articles_schema; Type: SCHEMA; Schema: -; Owner: compedia_server
--

CREATE SCHEMA articles_schema;


ALTER SCHEMA articles_schema OWNER TO compedia_server;

--
-- TOC entry 7 (class 2615 OID 16386)
-- Name: chat_schema; Type: SCHEMA; Schema: -; Owner: compedia_server
--

CREATE SCHEMA chat_schema;


ALTER SCHEMA chat_schema OWNER TO compedia_server;

SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- TOC entry 216 (class 1259 OID 16387)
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
-- TOC entry 217 (class 1259 OID 16393)
-- Name: articles_assets; Type: TABLE; Schema: articles_schema; Owner: compedia_server
--

CREATE TABLE articles_schema.articles_assets (
    name character varying(255) DEFAULT 'image'::character varying NOT NULL,
    id character varying(36) NOT NULL,
    article_id character varying(6) NOT NULL
);


ALTER TABLE articles_schema.articles_assets OWNER TO compedia_server;

--
-- TOC entry 218 (class 1259 OID 16397)
-- Name: articles_comments; Type: TABLE; Schema: articles_schema; Owner: compedia_server
--

CREATE TABLE articles_schema.articles_comments (
    id integer NOT NULL,
    content text NOT NULL,
    user_id character varying(36),
    date_posted timestamp with time zone DEFAULT now() NOT NULL,
    article_id character varying(6) NOT NULL,
    edited_at timestamp with time zone,
    parent_comment_id integer
);


ALTER TABLE articles_schema.articles_comments OWNER TO compedia_server;

--
-- TOC entry 219 (class 1259 OID 16403)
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
-- TOC entry 220 (class 1259 OID 16404)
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
-- TOC entry 221 (class 1259 OID 16407)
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
-- TOC entry 222 (class 1259 OID 16408)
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
-- TOC entry 223 (class 1259 OID 16411)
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
-- TOC entry 224 (class 1259 OID 16412)
-- Name: subjects; Type: TABLE; Schema: articles_schema; Owner: compedia_server
--

CREATE TABLE articles_schema.subjects (
    id integer NOT NULL,
    name character varying(255) NOT NULL
);


ALTER TABLE articles_schema.subjects OWNER TO compedia_server;

--
-- TOC entry 225 (class 1259 OID 16415)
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
-- TOC entry 226 (class 1259 OID 16416)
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
-- TOC entry 227 (class 1259 OID 16421)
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
-- TOC entry 228 (class 1259 OID 16427)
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
-- TOC entry 3474 (class 0 OID 16387)
-- Dependencies: 216
-- Data for Name: articles; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

COPY articles_schema.articles (id, title, content, date_posted, author_id, complexity, subject_id) FROM stdin;
\.


--
-- TOC entry 3475 (class 0 OID 16393)
-- Dependencies: 217
-- Data for Name: articles_assets; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

COPY articles_schema.articles_assets (name, id, article_id) FROM stdin;
\.


--
-- TOC entry 3476 (class 0 OID 16397)
-- Dependencies: 218
-- Data for Name: articles_comments; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

COPY articles_schema.articles_comments (id, content, user_id, date_posted, article_id, edited_at, parent_comment_id) FROM stdin;
\.


--
-- TOC entry 3478 (class 0 OID 16404)
-- Dependencies: 220
-- Data for Name: articles_ratings; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

COPY articles_schema.articles_ratings (id, user_id, positive, article_id) FROM stdin;
\.


--
-- TOC entry 3480 (class 0 OID 16408)
-- Dependencies: 222
-- Data for Name: comments_ratings; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

COPY articles_schema.comments_ratings (id, user_id, positive, comment_id) FROM stdin;
\.


--
-- TOC entry 3482 (class 0 OID 16412)
-- Dependencies: 224
-- Data for Name: subjects; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

COPY articles_schema.subjects (id, name) FROM stdin;
1	test
\.


--
-- TOC entry 3484 (class 0 OID 16416)
-- Dependencies: 226
-- Data for Name: users; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

COPY articles_schema.users (id, name, email, role, password) FROM stdin;
\.


--
-- TOC entry 3485 (class 0 OID 16421)
-- Dependencies: 227
-- Data for Name: chat_messages; Type: TABLE DATA; Schema: chat_schema; Owner: compedia_server
--

COPY chat_schema.chat_messages (id, session_id, sender_id, content, date_sent) FROM stdin;
1	24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe	24d127b7-1556-48ec-9850-c2eb2c1d775d	CONTENT OF MESSAGE	2025-12-29 21:31:17.813666+00
2	24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe	24d127b7-1556-48ec-9850-c2eb2c1d775d	CONTENT OF MESSAGE	2025-12-29 21:31:22.19391+00
3	24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe	24d127b7-1556-48ec-9850-c2eb2c1d775d	CONTENT OF MESSAGE	2025-12-29 21:31:22.653117+00
4	24d127b7-1556-48ec-9850-c2eb2c1d775d_94de8759-b150-4e15-af82-9ac096b1dc8a	24d127b7-1556-48ec-9850-c2eb2c1d775d	CONTENT OF MESSAGE	2025-12-29 21:31:38.47947+00
5	24d127b7-1556-48ec-9850-c2eb2c1d775d_94de8759-b150-4e15-af82-9ac096b1dc8a	24d127b7-1556-48ec-9850-c2eb2c1d775d	CONTENT OF MESSAGE	2025-12-29 21:31:38.956767+00
6	24d127b7-1556-48ec-9850-c2eb2c1d775d_94de8759-b150-4e15-af82-9ac096b1dc8a	24d127b7-1556-48ec-9850-c2eb2c1d775d	CONTENT OF MESSAGE	2025-12-29 21:31:39.460392+00
7	24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe	24d127b7-1556-48ec-9850-c2eb2c1d775d	THIS IS SENT FROM WEBSITE	2025-12-29 22:05:37.300263+00
8	24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe	24d127b7-1556-48ec-9850-c2eb2c1d775d	a	2025-12-29 22:06:05.07622+00
9	24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe	24d127b7-1556-48ec-9850-c2eb2c1d775d	aa	2025-12-29 22:06:33.449796+00
10	24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe	e6df5417-c23d-48a0-b202-24c00e4c6dfe	a	2025-12-29 22:07:11.665353+00
11	24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe	24d127b7-1556-48ec-9850-c2eb2c1d775d	TEST MESSAGE	2025-12-29 22:11:33.186708+00
12	24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe	24d127b7-1556-48ec-9850-c2eb2c1d775d	TEST MESSAGE SENT FROM USER 1	2025-12-29 22:12:18.397697+00
13	24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe	e6df5417-c23d-48a0-b202-24c00e4c6dfe	WORKING	2025-12-29 22:12:25.365776+00
14	24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe	24d127b7-1556-48ec-9850-c2eb2c1d775d	bbbb	2025-12-29 22:15:21.660734+00
15	24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe	e6df5417-c23d-48a0-b202-24c00e4c6dfe	lllll	2025-12-29 22:15:30.488504+00
\.


--
-- TOC entry 3492 (class 0 OID 0)
-- Dependencies: 219
-- Name: articles_comments_id_seq; Type: SEQUENCE SET; Schema: articles_schema; Owner: compedia_server
--

SELECT pg_catalog.setval('articles_schema.articles_comments_id_seq', 22, true);


--
-- TOC entry 3493 (class 0 OID 0)
-- Dependencies: 221
-- Name: articles_ratings_id_seq; Type: SEQUENCE SET; Schema: articles_schema; Owner: compedia_server
--

SELECT pg_catalog.setval('articles_schema.articles_ratings_id_seq', 12, true);


--
-- TOC entry 3494 (class 0 OID 0)
-- Dependencies: 223
-- Name: comments_ratings_id_seq; Type: SEQUENCE SET; Schema: articles_schema; Owner: compedia_server
--

SELECT pg_catalog.setval('articles_schema.comments_ratings_id_seq', 1, false);


--
-- TOC entry 3495 (class 0 OID 0)
-- Dependencies: 225
-- Name: subjects_id_seq; Type: SEQUENCE SET; Schema: articles_schema; Owner: compedia_server
--

SELECT pg_catalog.setval('articles_schema.subjects_id_seq', 1, true);


--
-- TOC entry 3496 (class 0 OID 0)
-- Dependencies: 228
-- Name: chat_messages_id_seq; Type: SEQUENCE SET; Schema: chat_schema; Owner: compedia_server
--

SELECT pg_catalog.setval('chat_schema.chat_messages_id_seq', 15, true);


--
-- TOC entry 3315 (class 2606 OID 16429)
-- Name: subjects Subject_pkey; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.subjects
    ADD CONSTRAINT "Subject_pkey" PRIMARY KEY (id);


--
-- TOC entry 3307 (class 2606 OID 16431)
-- Name: articles_comments article_comments_pkey; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles_comments
    ADD CONSTRAINT article_comments_pkey PRIMARY KEY (id);


--
-- TOC entry 3305 (class 2606 OID 16433)
-- Name: articles_assets articles_assets_pkey; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles_assets
    ADD CONSTRAINT articles_assets_pkey PRIMARY KEY (id);


--
-- TOC entry 3302 (class 2606 OID 16435)
-- Name: articles articles_pkey; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles
    ADD CONSTRAINT articles_pkey PRIMARY KEY (id);


--
-- TOC entry 3309 (class 2606 OID 16437)
-- Name: articles_ratings articles_ratings_pkey; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles_ratings
    ADD CONSTRAINT articles_ratings_pkey PRIMARY KEY (id);


--
-- TOC entry 3312 (class 2606 OID 16439)
-- Name: comments_ratings comments_ratings_pkey; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.comments_ratings
    ADD CONSTRAINT comments_ratings_pkey PRIMARY KEY (id);


--
-- TOC entry 3317 (class 2606 OID 16441)
-- Name: subjects uq_name; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.subjects
    ADD CONSTRAINT uq_name UNIQUE (name);


--
-- TOC entry 3319 (class 2606 OID 16443)
-- Name: users users_pkey; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.users
    ADD CONSTRAINT users_pkey PRIMARY KEY (id);


--
-- TOC entry 3321 (class 2606 OID 16445)
-- Name: chat_messages chat_messages_pkey; Type: CONSTRAINT; Schema: chat_schema; Owner: compedia_server
--

ALTER TABLE ONLY chat_schema.chat_messages
    ADD CONSTRAINT chat_messages_pkey PRIMARY KEY (id);


--
-- TOC entry 3303 (class 1259 OID 16446)
-- Name: fki_fk_author_id; Type: INDEX; Schema: articles_schema; Owner: compedia_server
--

CREATE INDEX fki_fk_author_id ON articles_schema.articles USING btree (author_id);


--
-- TOC entry 3313 (class 1259 OID 16447)
-- Name: fki_fk_comment_id; Type: INDEX; Schema: articles_schema; Owner: compedia_server
--

CREATE INDEX fki_fk_comment_id ON articles_schema.comments_ratings USING btree (comment_id);


--
-- TOC entry 3310 (class 1259 OID 16448)
-- Name: fki_fk_user_id; Type: INDEX; Schema: articles_schema; Owner: compedia_server
--

CREATE INDEX fki_fk_user_id ON articles_schema.articles_ratings USING btree (user_id);


--
-- TOC entry 3326 (class 2606 OID 16449)
-- Name: articles_comments fk_article_id; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles_comments
    ADD CONSTRAINT fk_article_id FOREIGN KEY (article_id) REFERENCES articles_schema.articles(id) MATCH FULL ON UPDATE CASCADE ON DELETE CASCADE NOT VALID;


--
-- TOC entry 3329 (class 2606 OID 16454)
-- Name: articles_ratings fk_article_id; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles_ratings
    ADD CONSTRAINT fk_article_id FOREIGN KEY (article_id) REFERENCES articles_schema.articles(id) MATCH FULL ON UPDATE CASCADE ON DELETE CASCADE NOT VALID;


--
-- TOC entry 3325 (class 2606 OID 16459)
-- Name: articles_assets fk_article_id2; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles_assets
    ADD CONSTRAINT fk_article_id2 FOREIGN KEY (article_id) REFERENCES articles_schema.articles(id) MATCH FULL ON UPDATE CASCADE ON DELETE CASCADE NOT VALID;


--
-- TOC entry 3322 (class 2606 OID 16464)
-- Name: articles fk_author_id2; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles
    ADD CONSTRAINT fk_author_id2 FOREIGN KEY (author_id) REFERENCES articles_schema.users(id) MATCH FULL ON UPDATE CASCADE ON DELETE SET NULL NOT VALID;


--
-- TOC entry 3331 (class 2606 OID 16469)
-- Name: comments_ratings fk_comment_id2; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.comments_ratings
    ADD CONSTRAINT fk_comment_id2 FOREIGN KEY (comment_id) REFERENCES articles_schema.articles_comments(id) MATCH FULL ON UPDATE CASCADE ON DELETE CASCADE NOT VALID;


--
-- TOC entry 3327 (class 2606 OID 16497)
-- Name: articles_comments fk_comment_parent_comment; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles_comments
    ADD CONSTRAINT fk_comment_parent_comment FOREIGN KEY (parent_comment_id) REFERENCES articles_schema.articles_comments(id) ON UPDATE CASCADE ON DELETE CASCADE;


--
-- TOC entry 3323 (class 2606 OID 16474)
-- Name: articles fk_subject_id; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles
    ADD CONSTRAINT fk_subject_id FOREIGN KEY (subject_id) REFERENCES articles_schema.subjects(id) NOT VALID;


--
-- TOC entry 3324 (class 2606 OID 16479)
-- Name: articles fk_subject_id2; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles
    ADD CONSTRAINT fk_subject_id2 FOREIGN KEY (subject_id) REFERENCES articles_schema.subjects(id) MATCH FULL ON UPDATE CASCADE ON DELETE SET NULL NOT VALID;


--
-- TOC entry 3328 (class 2606 OID 16484)
-- Name: articles_comments fk_user_id; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles_comments
    ADD CONSTRAINT fk_user_id FOREIGN KEY (user_id) REFERENCES articles_schema.users(id) MATCH FULL ON UPDATE CASCADE ON DELETE SET NULL NOT VALID;


--
-- TOC entry 3330 (class 2606 OID 16489)
-- Name: articles_ratings fk_user_id; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles_ratings
    ADD CONSTRAINT fk_user_id FOREIGN KEY (user_id) REFERENCES articles_schema.users(id) MATCH FULL ON UPDATE CASCADE ON DELETE SET NULL NOT VALID;


--
-- TOC entry 8 (class 2615 OID 16390)
-- Name: security; Type: SCHEMA; Schema: -; Owner: compedia_server
--

CREATE SCHEMA security;


ALTER SCHEMA security OWNER TO compedia_server;

--
-- TOC entry 229 (class 1259 OID 16450)
-- Name: refresh_tokens; Type: TABLE; Schema: security; Owner: compedia_server
--

CREATE TABLE security.refresh_tokens (
    id bigint NOT NULL,
    token character varying(1000) NOT NULL,
    uuid character varying(255) NOT NULL,
    active boolean NOT NULL DEFAULT true,
    expiry_date bigint NOT NULL
);


ALTER TABLE security.refresh_tokens OWNER TO compedia_server;

--
-- TOC entry 230 (class 1259 OID 16451)
-- Name: refresh_tokens_id_seq; Type: SEQUENCE; Schema: security; Owner: compedia_server
--

ALTER TABLE security.refresh_tokens ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME security.refresh_tokens_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);

--
-- TOC entry 3332 (class 2606 OID 16452)
-- Name: refresh_token refresh_token_pkey; Type: PK CONSTRAINT; Schema: security; Owner: compedia_server
--

ALTER TABLE ONLY security.refresh_tokens
    ADD CONSTRAINT refresh_tokens_pkey PRIMARY KEY (id);


-- Completed on 2026-03-10 19:11:57 UTC

--
-- PostgreSQL database dump complete
--

\unrestrict VLUTs8nxxZaTFDk4xwP1adXJkY4fs1HUpp1WaeWBp54BDSaSZuThC02ajuuad5r

