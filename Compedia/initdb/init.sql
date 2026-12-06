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
    date_posted timestamp(6) without time zone DEFAULT now() NOT NULL,
    author_id character varying(36),
    complexity character varying(100) NOT NULL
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
    date_posted timestamp(6) without time zone DEFAULT now() NOT NULL,
    article_id character varying(6) NOT NULL,
    edited_at timestamp(6) without time zone,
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
-- TOC entry 226 (class 1259 OID 16416)
-- Name: users; Type: TABLE; Schema: articles_schema; Owner: compedia_server
--

CREATE TABLE articles_schema.users (
    id character varying(36) NOT NULL,
    name character varying(200) NOT NULL,
    email character varying(200) NOT NULL,
    role character varying(200) NOT NULL,
    password character varying(255) NOT NULL,
    date_created timestamp(6) without time zone DEFAULT now(),
    terms_accepted boolean DEFAULT false NOT NULL,
    email_verified boolean DEFAULT false NOT NULL
);


ALTER TABLE articles_schema.users OWNER TO compedia_server;

--
-- Name: article_tags; Type: TABLE; Schema: articles_schema; Owner: compedia_server
--

CREATE TABLE articles_schema.article_tags (
    article_id character varying(6) NOT NULL,
    tag character varying(255)
);


ALTER TABLE articles_schema.article_tags OWNER TO compedia_server;

--
-- Name: science_articles; Type: TABLE; Schema: articles_schema; Owner: compedia_server
--

CREATE TABLE articles_schema.science_articles (
    doi character varying(255) NOT NULL,
    title character varying(255) NOT NULL,
    description text NOT NULL,
    url character varying(255)
);


ALTER TABLE articles_schema.science_articles OWNER TO compedia_server;

--
-- Name: science_article_authors; Type: TABLE; Schema: articles_schema; Owner: compedia_server
--

CREATE TABLE articles_schema.science_article_authors (
    doi character varying(255) NOT NULL,
    author character varying(255)
);


ALTER TABLE articles_schema.science_article_authors OWNER TO compedia_server;

--
-- Name: science_article_references; Type: TABLE; Schema: articles_schema; Owner: compedia_server
--

CREATE TABLE articles_schema.science_article_references (
    doi character varying(255) NOT NULL,
    reference_doi character varying(255) NOT NULL
);


ALTER TABLE articles_schema.science_article_references OWNER TO compedia_server;

--
-- Name: article_references; Type: TABLE; Schema: articles_schema; Owner: compedia_server
--

CREATE TABLE articles_schema.article_references (
    article_id character varying(6) NOT NULL,
    reference_id character varying(255) NOT NULL
);


ALTER TABLE articles_schema.article_references OWNER TO compedia_server;

--
-- Name: follows; Type: TABLE; Schema: articles_schema; Owner: compedia_server
--

CREATE TABLE articles_schema.follows (
    id integer NOT NULL,
    follower_id character varying(36) NOT NULL,
    followee_id character varying(36) NOT NULL,
    date_created timestamp(6) without time zone NOT NULL
);


ALTER TABLE articles_schema.follows OWNER TO compedia_server;

--
-- Name: follows_id_seq; Type: SEQUENCE; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE articles_schema.follows ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME articles_schema.follows_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: followed_tags; Type: TABLE; Schema: articles_schema; Owner: compedia_server
--

CREATE TABLE articles_schema.followed_tags (
    id integer NOT NULL,
    user_id character varying(36) NOT NULL,
    tag character varying(30) NOT NULL,
    date_created timestamp(6) without time zone NOT NULL
);


ALTER TABLE articles_schema.followed_tags OWNER TO compedia_server;

--
-- Name: followed_tags_id_seq; Type: SEQUENCE; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE articles_schema.followed_tags ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME articles_schema.followed_tags_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: notifications; Type: TABLE; Schema: articles_schema; Owner: compedia_server
--

CREATE TABLE articles_schema.notifications (
    id integer NOT NULL,
    recipient_id character varying(36) NOT NULL,
    author_id character varying(36) NOT NULL,
    article_id character varying(6) NOT NULL,
    type character varying(50) NOT NULL,
    is_read boolean NOT NULL,
    date_created timestamp(6) without time zone NOT NULL
);


ALTER TABLE articles_schema.notifications OWNER TO compedia_server;

--
-- Name: notifications_id_seq; Type: SEQUENCE; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE articles_schema.notifications ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME articles_schema.notifications_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: user_actions_requests; Type: TABLE; Schema: articles_schema; Owner: compedia_server
--

CREATE TABLE articles_schema.user_actions_requests (
    id character varying(255) NOT NULL,
    user_id character varying(36),
    type character varying(255),
    expiration_date timestamp(6) without time zone,
    data jsonb
);


ALTER TABLE articles_schema.user_actions_requests OWNER TO compedia_server;

--
-- TOC entry 227 (class 1259 OID 16421)
-- Name: chat_messages; Type: TABLE; Schema: chat_schema; Owner: compedia_server
--

CREATE TABLE chat_schema.chat_messages (
    id bigint NOT NULL,
    session_id character varying(73) NOT NULL,
    sender_id character varying(36) NOT NULL,
    content text NOT NULL,
    date_sent timestamp(6) without time zone DEFAULT now() NOT NULL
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

COPY articles_schema.articles (id, title, content, date_posted, author_id, complexity) FROM stdin;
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
-- TOC entry 3484 (class 0 OID 16416)
-- Dependencies: 226
-- Data for Name: users; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

COPY articles_schema.users (id, name, email, role, password) FROM stdin;
\.


--
-- Data for Name: article_tags; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

COPY articles_schema.article_tags (article_id, tag) FROM stdin;
\.


--
-- Data for Name: science_articles; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

COPY articles_schema.science_articles (doi, title, description, url) FROM stdin;
\.


--
-- Data for Name: science_article_authors; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

COPY articles_schema.science_article_authors (doi, author) FROM stdin;
\.


--
-- Data for Name: science_article_references; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

COPY articles_schema.science_article_references (doi, reference_doi) FROM stdin;
\.


--
-- Data for Name: article_references; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

COPY articles_schema.article_references (article_id, reference_id) FROM stdin;
\.


--
-- Data for Name: follows; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

COPY articles_schema.follows (id, follower_id, followee_id, date_created) FROM stdin;
\.


--
-- Data for Name: followed_tags; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

COPY articles_schema.followed_tags (id, user_id, tag, date_created) FROM stdin;
\.


--
-- Data for Name: notifications; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

COPY articles_schema.notifications (id, recipient_id, author_id, article_id, type, is_read, date_created) FROM stdin;
\.


--
-- Data for Name: user_actions_requests; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

COPY articles_schema.user_actions_requests (id, user_id, type, expiration_date, data) FROM stdin;
\.


--
-- TOC entry 3485 (class 0 OID 16421)
-- Dependencies: 227
-- Data for Name: chat_messages; Type: TABLE DATA; Schema: chat_schema; Owner: compedia_server
--

COPY chat_schema.chat_messages (id, session_id, sender_id, content, date_sent) FROM stdin;
1	24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe	24d127b7-1556-48ec-9850-c2eb2c1d775d	CONTENT OF MESSAGE	2025-12-29 21:31:17.813666
2	24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe	24d127b7-1556-48ec-9850-c2eb2c1d775d	CONTENT OF MESSAGE	2025-12-29 21:31:22.19391
3	24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe	24d127b7-1556-48ec-9850-c2eb2c1d775d	CONTENT OF MESSAGE	2025-12-29 21:31:22.653117
4	24d127b7-1556-48ec-9850-c2eb2c1d775d_94de8759-b150-4e15-af82-9ac096b1dc8a	24d127b7-1556-48ec-9850-c2eb2c1d775d	CONTENT OF MESSAGE	2025-12-29 21:31:38.47947
5	24d127b7-1556-48ec-9850-c2eb2c1d775d_94de8759-b150-4e15-af82-9ac096b1dc8a	24d127b7-1556-48ec-9850-c2eb2c1d775d	CONTENT OF MESSAGE	2025-12-29 21:31:38.956767
6	24d127b7-1556-48ec-9850-c2eb2c1d775d_94de8759-b150-4e15-af82-9ac096b1dc8a	24d127b7-1556-48ec-9850-c2eb2c1d775d	CONTENT OF MESSAGE	2025-12-29 21:31:39.460392
7	24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe	24d127b7-1556-48ec-9850-c2eb2c1d775d	THIS IS SENT FROM WEBSITE	2025-12-29 22:05:37.300263
8	24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe	24d127b7-1556-48ec-9850-c2eb2c1d775d	a	2025-12-29 22:06:05.07622
9	24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe	24d127b7-1556-48ec-9850-c2eb2c1d775d	aa	2025-12-29 22:06:33.449796
10	24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe	e6df5417-c23d-48a0-b202-24c00e4c6dfe	a	2025-12-29 22:07:11.665353
11	24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe	24d127b7-1556-48ec-9850-c2eb2c1d775d	TEST MESSAGE	2025-12-29 22:11:33.186708
12	24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe	24d127b7-1556-48ec-9850-c2eb2c1d775d	TEST MESSAGE SENT FROM USER 1	2025-12-29 22:12:18.397697
13	24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe	e6df5417-c23d-48a0-b202-24c00e4c6dfe	WORKING	2025-12-29 22:12:25.365776
14	24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe	24d127b7-1556-48ec-9850-c2eb2c1d775d	bbbb	2025-12-29 22:15:21.660734
15	24d127b7-1556-48ec-9850-c2eb2c1d775d_e6df5417-c23d-48a0-b202-24c00e4c6dfe	e6df5417-c23d-48a0-b202-24c00e4c6dfe	lllll	2025-12-29 22:15:30.488504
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
-- TOC entry 3496 (class 0 OID 0)
-- Dependencies: 228
-- Name: chat_messages_id_seq; Type: SEQUENCE SET; Schema: chat_schema; Owner: compedia_server
--

SELECT pg_catalog.setval('chat_schema.chat_messages_id_seq', 15, true);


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
-- TOC entry 3319 (class 2606 OID 16443)
-- Name: users users_pkey; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.users
    ADD CONSTRAINT users_pkey PRIMARY KEY (id);


--
-- Name: follows_id_seq; Type: SEQUENCE SET; Schema: articles_schema; Owner: compedia_server
--

SELECT pg_catalog.setval('articles_schema.follows_id_seq', 1, false);


--
-- Name: followed_tags_id_seq; Type: SEQUENCE SET; Schema: articles_schema; Owner: compedia_server
--

SELECT pg_catalog.setval('articles_schema.followed_tags_id_seq', 1, false);


--
-- Name: notifications_id_seq; Type: SEQUENCE SET; Schema: articles_schema; Owner: compedia_server
--

SELECT pg_catalog.setval('articles_schema.notifications_id_seq', 1, false);


--
-- Name: follows follows_pkey; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.follows
    ADD CONSTRAINT follows_pkey PRIMARY KEY (id);


--
-- Name: follows uq_follows_follower_followee; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.follows
    ADD CONSTRAINT uq_follows_follower_followee UNIQUE (follower_id, followee_id);


--
-- Name: followed_tags followed_tags_pkey; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.followed_tags
    ADD CONSTRAINT followed_tags_pkey PRIMARY KEY (id);


--
-- Name: followed_tags uq_followed_tags_user_tag; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.followed_tags
    ADD CONSTRAINT uq_followed_tags_user_tag UNIQUE (user_id, tag);


--
-- Name: notifications notifications_pkey; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.notifications
    ADD CONSTRAINT notifications_pkey PRIMARY KEY (id);


--
-- Name: science_articles science_articles_pkey; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.science_articles
    ADD CONSTRAINT science_articles_pkey PRIMARY KEY (doi);


--
-- Name: science_articles uq_science_articles_url; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.science_articles
    ADD CONSTRAINT uq_science_articles_url UNIQUE (url);


--
-- Name: user_actions_requests user_actions_requests_pkey; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.user_actions_requests
    ADD CONSTRAINT user_actions_requests_pkey PRIMARY KEY (id);


--
-- Name: articles_ratings uq_articles_ratings_user_article; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles_ratings
    ADD CONSTRAINT uq_articles_ratings_user_article UNIQUE (user_id, article_id);


--
-- Name: comments_ratings uq_comments_ratings_user_comment; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.comments_ratings
    ADD CONSTRAINT uq_comments_ratings_user_comment UNIQUE (user_id, comment_id);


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
-- Name: idx_notifications_recipient_read; Type: INDEX; Schema: articles_schema; Owner: compedia_server
--

CREATE INDEX idx_notifications_recipient_read ON articles_schema.notifications USING btree (recipient_id, is_read);


--
-- Name: idx_article_tags_article_id; Type: INDEX; Schema: articles_schema; Owner: compedia_server
--

CREATE INDEX idx_article_tags_article_id ON articles_schema.article_tags USING btree (article_id);


--
-- Name: idx_article_references_article_id; Type: INDEX; Schema: articles_schema; Owner: compedia_server
--

CREATE INDEX idx_article_references_article_id ON articles_schema.article_references USING btree (article_id);


--
-- Name: idx_science_article_authors_doi; Type: INDEX; Schema: articles_schema; Owner: compedia_server
--

CREATE INDEX idx_science_article_authors_doi ON articles_schema.science_article_authors USING btree (doi);


--
-- Name: idx_science_article_references_doi; Type: INDEX; Schema: articles_schema; Owner: compedia_server
--

CREATE INDEX idx_science_article_references_doi ON articles_schema.science_article_references USING btree (doi);


--
-- Name: idx_follows_followee_id; Type: INDEX; Schema: articles_schema; Owner: compedia_server
--

CREATE INDEX idx_follows_followee_id ON articles_schema.follows USING btree (followee_id);


--
-- Name: article_tags fk_article_tags_article; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.article_tags
    ADD CONSTRAINT fk_article_tags_article FOREIGN KEY (article_id) REFERENCES articles_schema.articles(id);


--
-- Name: article_references fk_article_references_article; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.article_references
    ADD CONSTRAINT fk_article_references_article FOREIGN KEY (article_id) REFERENCES articles_schema.articles(id);


--
-- Name: article_references fk_article_references_reference; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.article_references
    ADD CONSTRAINT fk_article_references_reference FOREIGN KEY (reference_id) REFERENCES articles_schema.science_articles(doi);


--
-- Name: science_article_authors fk_science_article_authors_doi; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.science_article_authors
    ADD CONSTRAINT fk_science_article_authors_doi FOREIGN KEY (doi) REFERENCES articles_schema.science_articles(doi);


--
-- Name: science_article_references fk_science_article_references_doi; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.science_article_references
    ADD CONSTRAINT fk_science_article_references_doi FOREIGN KEY (doi) REFERENCES articles_schema.science_articles(doi);


--
-- Name: science_article_references fk_science_article_references_reference; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.science_article_references
    ADD CONSTRAINT fk_science_article_references_reference FOREIGN KEY (reference_doi) REFERENCES articles_schema.science_articles(doi);


--
-- Name: follows fk_follows_follower; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.follows
    ADD CONSTRAINT fk_follows_follower FOREIGN KEY (follower_id) REFERENCES articles_schema.users(id) ON DELETE CASCADE;


--
-- Name: follows fk_follows_followee; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.follows
    ADD CONSTRAINT fk_follows_followee FOREIGN KEY (followee_id) REFERENCES articles_schema.users(id) ON DELETE CASCADE;


--
-- Name: followed_tags fk_followed_tags_user; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.followed_tags
    ADD CONSTRAINT fk_followed_tags_user FOREIGN KEY (user_id) REFERENCES articles_schema.users(id) ON DELETE CASCADE;


--
-- Name: notifications fk_notifications_recipient; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.notifications
    ADD CONSTRAINT fk_notifications_recipient FOREIGN KEY (recipient_id) REFERENCES articles_schema.users(id) ON DELETE CASCADE;


--
-- Name: notifications fk_notifications_author; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.notifications
    ADD CONSTRAINT fk_notifications_author FOREIGN KEY (author_id) REFERENCES articles_schema.users(id) ON DELETE CASCADE;


--
-- Name: notifications fk_notifications_article; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.notifications
    ADD CONSTRAINT fk_notifications_article FOREIGN KEY (article_id) REFERENCES articles_schema.articles(id) ON DELETE CASCADE;


--
-- Name: user_actions_requests fk_user_actions_requests_user; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.user_actions_requests
    ADD CONSTRAINT fk_user_actions_requests_user FOREIGN KEY (user_id) REFERENCES articles_schema.users(id);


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

