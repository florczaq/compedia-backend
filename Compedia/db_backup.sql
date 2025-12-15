--
-- PostgreSQL database dump
--

\restrict 9tHc5s80NiaLwuRmUXLbiuAyib5yxWDGieyX4a4V23DghZZnwR08zbBqYFAS4u1

-- Dumped from database version 18.1 (Debian 18.1-1.pgdg13+2)
-- Dumped by pg_dump version 18.1

-- Started on 2025-12-15 23:27:17 UTC

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET transaction_timeout = 0;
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
    author_id character varying(36) NOT NULL,
    complexity character varying(100),
    subject_id integer
);


ALTER TABLE articles_schema.articles OWNER TO compedia_server;

--
-- TOC entry 222 (class 1259 OID 16417)
-- Name: articles_assets; Type: TABLE; Schema: articles_schema; Owner: compedia_server
--

CREATE TABLE articles_schema.articles_assets (
    id integer NOT NULL,
    name character varying(255) DEFAULT 'asset'::character varying NOT NULL,
    path character varying(255) NOT NULL,
    article_id character varying(6)
);


ALTER TABLE articles_schema.articles_assets OWNER TO compedia_server;

--
-- TOC entry 230 (class 1259 OID 16530)
-- Name: articles_assets_id_seq; Type: SEQUENCE; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE articles_schema.articles_assets ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME articles_schema.articles_assets_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- TOC entry 223 (class 1259 OID 16428)
-- Name: articles_comments; Type: TABLE; Schema: articles_schema; Owner: compedia_server
--

CREATE TABLE articles_schema.articles_comments (
    id integer CONSTRAINT article_comments_id_not_null NOT NULL,
    content text CONSTRAINT article_comments_content_not_null NOT NULL,
    user_id character varying(36) CONSTRAINT article_comments_user_id_not_null NOT NULL,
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
    rating boolean,
    article_id character varying(6) NOT NULL
);


ALTER TABLE articles_schema.articles_ratings OWNER TO compedia_server;

--
-- TOC entry 231 (class 1259 OID 16531)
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
    rating boolean,
    comment_id integer NOT NULL
);


ALTER TABLE articles_schema.comments_ratings OWNER TO compedia_server;

--
-- TOC entry 232 (class 1259 OID 16532)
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
-- TOC entry 3499 (class 0 OID 16391)
-- Dependencies: 220
-- Data for Name: articles; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

COPY articles_schema.articles (id, title, content, date_posted, author_id, complexity, subject_id) FROM stdin;
\.


--
-- TOC entry 3501 (class 0 OID 16417)
-- Dependencies: 222
-- Data for Name: articles_assets; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

COPY articles_schema.articles_assets (id, name, path, article_id) FROM stdin;
\.


--
-- TOC entry 3502 (class 0 OID 16428)
-- Dependencies: 223
-- Data for Name: articles_comments; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

COPY articles_schema.articles_comments (id, content, user_id, date_posted, article_id, edited_at) FROM stdin;
\.


--
-- TOC entry 3504 (class 0 OID 16452)
-- Dependencies: 225
-- Data for Name: articles_ratings; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

COPY articles_schema.articles_ratings (id, user_id, rating, article_id) FROM stdin;
\.


--
-- TOC entry 3505 (class 0 OID 16468)
-- Dependencies: 226
-- Data for Name: comments_ratings; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

COPY articles_schema.comments_ratings (id, user_id, rating, comment_id) FROM stdin;
\.


--
-- TOC entry 3500 (class 0 OID 16404)
-- Dependencies: 221
-- Data for Name: subjects; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

COPY articles_schema.subjects (id, name) FROM stdin;
1	test
\.


--
-- TOC entry 3503 (class 0 OID 16441)
-- Dependencies: 224
-- Data for Name: users; Type: TABLE DATA; Schema: articles_schema; Owner: compedia_server
--

COPY articles_schema.users (id, name, email, role, password) FROM stdin;
\.


--
-- TOC entry 3506 (class 0 OID 16476)
-- Dependencies: 227
-- Data for Name: chat_messages; Type: TABLE DATA; Schema: chat_schema; Owner: compedia_server
--

COPY chat_schema.chat_messages (id, session_id, sender_id, content, date_sent) FROM stdin;
\.


--
-- TOC entry 3517 (class 0 OID 0)
-- Dependencies: 230
-- Name: articles_assets_id_seq; Type: SEQUENCE SET; Schema: articles_schema; Owner: compedia_server
--

SELECT pg_catalog.setval('articles_schema.articles_assets_id_seq', 1, false);


--
-- TOC entry 3518 (class 0 OID 0)
-- Dependencies: 229
-- Name: articles_comments_id_seq; Type: SEQUENCE SET; Schema: articles_schema; Owner: compedia_server
--

SELECT pg_catalog.setval('articles_schema.articles_comments_id_seq', 1, false);


--
-- TOC entry 3519 (class 0 OID 0)
-- Dependencies: 231
-- Name: articles_ratings_id_seq; Type: SEQUENCE SET; Schema: articles_schema; Owner: compedia_server
--

SELECT pg_catalog.setval('articles_schema.articles_ratings_id_seq', 1, false);


--
-- TOC entry 3520 (class 0 OID 0)
-- Dependencies: 232
-- Name: comments_ratings_id_seq; Type: SEQUENCE SET; Schema: articles_schema; Owner: compedia_server
--

SELECT pg_catalog.setval('articles_schema.comments_ratings_id_seq', 1, false);


--
-- TOC entry 3521 (class 0 OID 0)
-- Dependencies: 228
-- Name: subjects_id_seq; Type: SEQUENCE SET; Schema: articles_schema; Owner: compedia_server
--

SELECT pg_catalog.setval('articles_schema.subjects_id_seq', 1, true);


--
-- TOC entry 3330 (class 2606 OID 16410)
-- Name: subjects Subject_pkey; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.subjects
    ADD CONSTRAINT "Subject_pkey" PRIMARY KEY (id);


--
-- TOC entry 3334 (class 2606 OID 16440)
-- Name: articles_comments article_comments_pkey; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles_comments
    ADD CONSTRAINT article_comments_pkey PRIMARY KEY (id);


--
-- TOC entry 3332 (class 2606 OID 16427)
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
-- TOC entry 3338 (class 2606 OID 16459)
-- Name: articles_ratings articles_ratings_pkey; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles_ratings
    ADD CONSTRAINT articles_ratings_pkey PRIMARY KEY (id);


--
-- TOC entry 3341 (class 2606 OID 16475)
-- Name: comments_ratings comments_ratings_pkey; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.comments_ratings
    ADD CONSTRAINT comments_ratings_pkey PRIMARY KEY (id);


--
-- TOC entry 3336 (class 2606 OID 16450)
-- Name: users users_pkey; Type: CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.users
    ADD CONSTRAINT users_pkey PRIMARY KEY (id);


--
-- TOC entry 3344 (class 2606 OID 16488)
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
-- TOC entry 3342 (class 1259 OID 16511)
-- Name: fki_fk_comment_id; Type: INDEX; Schema: articles_schema; Owner: compedia_server
--

CREATE INDEX fki_fk_comment_id ON articles_schema.comments_ratings USING btree (comment_id);


--
-- TOC entry 3339 (class 1259 OID 16517)
-- Name: fki_fk_user_id; Type: INDEX; Schema: articles_schema; Owner: compedia_server
--

CREATE INDEX fki_fk_user_id ON articles_schema.articles_ratings USING btree (user_id);


--
-- TOC entry 3347 (class 2606 OID 16501)
-- Name: articles_assets fk_article_id; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles_assets
    ADD CONSTRAINT fk_article_id FOREIGN KEY (article_id) REFERENCES articles_schema.articles(id) MATCH FULL NOT VALID;


--
-- TOC entry 3348 (class 2606 OID 16523)
-- Name: articles_comments fk_article_id; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles_comments
    ADD CONSTRAINT fk_article_id FOREIGN KEY (article_id) REFERENCES articles_schema.articles(id) NOT VALID;


--
-- TOC entry 3349 (class 2606 OID 16518)
-- Name: articles_ratings fk_article_id; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles_ratings
    ADD CONSTRAINT fk_article_id FOREIGN KEY (article_id) REFERENCES articles_schema.articles(id) NOT VALID;


--
-- TOC entry 3345 (class 2606 OID 16490)
-- Name: articles fk_author_id; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles
    ADD CONSTRAINT fk_author_id FOREIGN KEY (author_id) REFERENCES articles_schema.users(id) MATCH FULL ON UPDATE CASCADE NOT VALID;


--
-- TOC entry 3351 (class 2606 OID 16506)
-- Name: comments_ratings fk_comment_id; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.comments_ratings
    ADD CONSTRAINT fk_comment_id FOREIGN KEY (comment_id) REFERENCES articles_schema.articles_comments(id) MATCH FULL NOT VALID;


--
-- TOC entry 3346 (class 2606 OID 16496)
-- Name: articles fk_subject_id; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles
    ADD CONSTRAINT fk_subject_id FOREIGN KEY (subject_id) REFERENCES articles_schema.subjects(id) NOT VALID;


--
-- TOC entry 3350 (class 2606 OID 16512)
-- Name: articles_ratings fk_user_id; Type: FK CONSTRAINT; Schema: articles_schema; Owner: compedia_server
--

ALTER TABLE ONLY articles_schema.articles_ratings
    ADD CONSTRAINT fk_user_id FOREIGN KEY (user_id) REFERENCES articles_schema.users(id) MATCH FULL NOT VALID;


-- Completed on 2025-12-15 23:27:18 UTC

--
-- PostgreSQL database dump complete
--

\unrestrict 9tHc5s80NiaLwuRmUXLbiuAyib5yxWDGieyX4a4V23DghZZnwR08zbBqYFAS4u1

