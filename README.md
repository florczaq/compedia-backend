# Compedia API

## What is Compedia?

It's an open-source application helping students and professors to share their knowledge and resources. It provides a
platform for users to create and share educational content, discuss topics, and collaborate on projects. The application
is designed to foster a community of learners and educators, making it easier for them to connect and share their
expertise.

## Features

- Articles with complexity levels, tags, up/down votes and threaded comments
- Full-text article search (SQL based)
- Scientific references: DOI metadata (Crossref / DataCite) and citation graphs
- PDF import: turns a PDF into an article using its text layer, with an Ollama vision model as a fallback for scans
- Image assets attached to articles
- Real-time chat over STOMP/WebSocket
- JWT authentication (access + refresh tokens) and per-client rate limiting

## Installation

To install Compedia, follow these steps:

1. Clone the repository:

```bash
  git clone https://github.com/florczaq/compedia-backend
```

2. Navigate to the application directory:

```bash 
  cd compedia-backend/Compedia
```

3. Create a `.env` file in that directory:

```
POSTGRES_USER=
POSTGRES_PASSWORD=
POSTGRES_DB=
PGADMIN_EMAIL=
PGADMIN_PASSWORD=
JWT_SECRET_KEY=
EMAIL_PASSWORD=
```

4. Start the application (PostgreSQL, pgAdmin, Ollama and the server):

```bash
  docker compose up -d
```

   On first start Ollama pulls the `llava:7b-v1.6-mistral-q4_0` model used by PDF import, which takes a while and
   needs roughly 4-6 GB of RAM.

5. The application will be available at `http://localhost:8080` (pgAdmin at `http://localhost:15432`).
6. To stop the application, run:

    <i>Add `-v` flag to remove volumes and start with an empty database</i> 
```bash
  docker compose down
```
## Authentication

| Method | Endpoint         | Description                                                     |
|--------|------------------|-----------------------------------------------------------------|
| `POST` | `/auth/register` | Create an account (`email`, `password`, `name`); returns tokens |
| `POST` | `/auth/login`    | Sign in (`email`, `password`); returns tokens                   |
| `POST` | `/auth/refresh`  | Exchange a `refreshToken` (JSON body) for new tokens            |
| `POST` | `/auth/logout`   | Invalidate a `refreshToken` (JSON body)                         |

The role is derived from the email on registration: `@student.pk.edu.pl` → `STUDENT`, `@pk.edu.pl` → `PROFESSOR`,
anything else → `USER`. Token responses include a `role` field, and both tokens carry a `role` claim.

Send the access token as `Authorization: Bearer <token>`. `GET /auth/refresh?t=...` is deprecated because the token
ends up in access logs.

## REST API

| Method | Endpoint                              | Auth | Description                                         |
|--------|---------------------------------------|------|-----------------------------------------------------|
| `GET`  | `/`                                   |      | Welcome page                                        |
| `GET`  | `/api/v1/articles/assets/{assetId}`   |      | Retrieve an asset (image) by its ID                 |
| `POST` | `/api/v1/articles/assets`             | 🔒   | Upload a new asset (multipart/form-data, max 50 MB) |
| `POST` | `/api/v1/articles/pdf-import`         | 🔒   | Submit a PDF for async import; returns a job ID     |
| `GET`  | `/api/v1/articles/pdf-import/{jobId}` | 🔒   | Poll the status of a PDF import job                 |

Accepted asset types: `image/jpeg`, `image/png`, `image/gif`. The uploaded file must be sent as a multipart form-data
request with the file field named `file`. The response will contain the asset's unique ID, which can be used to retrieve
the asset later.

PDF import accepts a `multipart/form-data` request with fields `pdf` (file, max 50 MB), `title`, and `complexity`
(`SIMPLE` | `INTERMEDIATE` | `COMPLEX`). The response contains a `jobId` that can be polled via the status endpoint
until the job reaches `DONE` or `FAILED`.

## WebSocket

The application uses STOMP over WebSocket for real-time chat.

| Destination                        | Direction       | Description                                        |
|------------------------------------|-----------------|----------------------------------------------------|
| `/app/chat`                        | Client → Server | Send a chat message (requires `SESSION_ID` header) |
| `/user/queue/messages`             | Server → Client | Messages of all your conversations                 |
| `/user/queue/errors`               | Server → Client | Why a message was refused                          |

### Authentication

The WebSocket handshake needs no token (browsers can't set headers on it). Send the access token in the STOMP
`CONNECT` frame instead: `Authorization: Bearer <accessToken>`. A `CONNECT` without a valid token is refused, and
clients may only subscribe to `/user/queue/...`. The sender of a message is always the connected user.

### Session ids

A session id is the two user ids joined by `_` in sorted order. Get it from the `chatSessionWith(userId)` query rather
than building it. Only the two participants can read the history or send into the session.

### Subscribing to messages

Subscribe to `/user/queue/messages`. Every message of a session is delivered to both participants (the sender
too, so their other tabs stay in sync).

### Example: sending a chat message via STOMP (SockJS)

Connect to the WebSocket endpoint at `/api/chat` (SockJS is also supported). A `SESSION_ID` header identifying the
chat session must be sent with every message. The payload is a JSON object matching the `MessageDTO` structure;
`senderId` is ignored.

```javascript
const socket = new SockJS('http://localhost:8080/api/chat');
const stompClient = Stomp.over(socket);

stompClient.connect({Authorization: 'Bearer ' + accessToken}, () => {
    // Subscribe to receive messages for this session
    stompClient.subscribe('/user/queue/messages', (frame) => {
        const message = JSON.parse(frame.body);
        console.log('Received:', message);
        // { senderId: "user-123", content: "Hello!", dateSent: "2026-03-07T12:00:00" }
    });

    // Send a message — SESSION_ID header is required
    stompClient.send('/app/chat', {SESSION_ID: 'your-session-id'}, JSON.stringify({
        content: 'Hello!',
        dateSent: null   // optional — server uses current time when null
    }));
});
```

## GraphQL API

- The GraphQL API is available at `http://localhost:8080/graphql`. You can use tools like Postman to
  interact with the API and test your queries and mutations.
- More query examples available in [QUERIES.md](./Compedia/docs/QUERIES.md) file.
- More mutation examples available in [MUTATIONS.md](./Compedia/docs/MUTATIONS.md) file.

### Example Query

```
query {
  articles(page: 0, size: 10, sortBy: "datePosted", ascending: false) {
    content {
      id
      title
      author {
        name
      }
      complexity
      rating {
        positive
        negative
      }
      tags
    }
    page
    size
    totalElements
    totalPages
  }
}
```

### Queries

| Query                        | Arguments                                                         | Returns                    | Description                       |
|------------------------------|-------------------------------------------------------------------|----------------------------|-----------------------------------|
| `articles`                   | `page`, `size`, `search?`, `complexity?`, `sortBy?`, `ascending?` | `PagedArticles!`           | Paginated list of articles        |
| `article`                    | `id: String!`                                                     | `Article!`                 | Get a single article by ID        |
| `comments`                   | `articleId`, `page`, `size`, `sortBy?`, `ascending?`              | `PagedComments!`           | Paginated comments for an article |
| `complexities`               | —                                                                 | `[ArticleComplexity]!`     | List all complexity enum values   |
| `scienceArticleMetadata`     | `doi: String!`                                                    | `ScienceArtMetadata!`      | Resolve DOI metadata for a paper  |
| `scienceArticleGraph`        | `doi: String!`, `level: Int!`                                     | `ScientificArticlesGraph!` | Reference graph for a paper       |
| `chatSessions`               | —                                                                 | `[ChatSessionInfo!]!`      | The signed-in user's chats        |
| `chatHistory`                | `sessionId: String!`                                              | `[Message!]!`              | History (participants only)       |
| `chatSessionWith`            | `userId: ID!`                                                     | `ChatSessionInfo!`         | The one chat with a user          |
| `getCurrentUser`             | —                                                                 | `User!`                    | Get the authenticated user        |
| `getUserById`                | `id: String!`                                                     | `User!`                    | Get a user by ID                  |
| `getActionDetails`           | `actionId: String!`                                               | `UserActionRequest!`       | Get a pending user action request |
| `requestUsersEmailChange`    | `email: String!`                                                  | `Boolean`                  | Initiate email change flow        |
| `requestUsersPasswordChange` | —                                                                 | `Boolean`                  | Initiate password reset flow      |
| `followers`                  | `userId: ID!`, `page?`, `size?`                                   | `PagedUsers!`              | Users following a user            |
| `following`                  | `userId: ID!`, `page?`, `size?`                                   | `PagedUsers!`              | Users a user follows              |
| `followedTags`               | —                                                                 | `[String!]!`               | Tags you follow                   |
| `followedTagsFeed`           | `page?`, `size?`                                                  | `PagedArticles!`           | Recent articles on followed tags  |
| `notifications`              | `page?`, `size?`                                                  | `PagedNotifications!`      | Your notifications, newest first  |
| `unreadNotificationCount`    | —                                                                 | `Int!`                     | Number of unread notifications    |

### Mutations

| Mutation              | Arguments                                                       | Returns          | Description                          |
|-----------------------|-----------------------------------------------------------------|------------------|--------------------------------------|
| `addArticle`          | `title`, `content`, `complexity`, `references?`                 | `Article!`       | Create a new article                 |
| `editArticle`         | `articleId`, `title?`, `content?`, `complexity?`, `references?` | `Article!`       | Edit an existing article             |
| `deleteArticle`       | `articleId: ID!`                                                | `Boolean!`       | Delete an article                    |
| `addComment`          | `articleId`, `content`, `parentCommentId?`                      | `Comment!`       | Add a comment to an article          |
| `editComment`         | `commentId`, `newContent`                                       | `Comment!`       | Edit an existing comment             |
| `deleteComment`       | `commentId: Int!`                                               | `Boolean!`       | Delete a comment                     |
| `rateArticle`         | `articleId`, `positive`                                         | `String!`        | Rate an article                      |
| `unrateArticle`       | `articleId: ID!`                                                | `String!`        | Remove your vote from an article     |
| `rateComment`         | `commentId`, `positive`                                         | `Int!`           | Rate a comment                       |
| `unrateComment`       | `commentId: Int!`                                               | `Int!`           | Remove your vote from a comment      |
| `uploadAssetMetadata` | `id`, `name`, `articleId`                                       | `String`         | Link an uploaded asset to an article |
| `editAssetMetadata`   | `id`, `name`                                                    | `AssetMetadata!` | Rename an asset                      |
| `changeUsersName`     | `name`                                                          | `User`           | Change the authenticated user's name |
| `changeUsersEmail`    | `email`, `actionId`                                             | `User`           | Confirm an email change              |
| `changeUsersPassword` | `password`, `actionId`                                          | `User`           | Confirm a password reset             |
| `followUser`          | `userId: ID!`                                                   | `Boolean!`       | Follow a user (idempotent)           |
| `unfollowUser`        | `userId: ID!`                                                   | `Boolean!`       | Unfollow a user (idempotent)         |
| `followTag`           | `tag: String!`                                                  | `Boolean!`       | Follow a tag (idempotent)            |
| `unfollowTag`         | `tag: String!`                                                  | `Boolean!`       | Unfollow a tag (idempotent)          |
| `markNotificationRead`| `id: ID!`                                                       | `Boolean!`       | Mark one notification as read        |
| `markAllNotificationsRead` | —                                                          | `Int!`           | Mark all as read, returns the count  |

### Schema Objects

#### `Article`

| Field        | Type                    | Description                                                        |
|--------------|-------------------------|--------------------------------------------------------------------|
| `id`         | `ID!`                   | Unique identifier                                                  |
| `title`      | `String!`               | Article title                                                      |
| `content`    | `String!`               | Article body content                                               |
| `datePosted` | `String!`               | Date the article was posted                                        |
| `author`     | `User`                  | Author of the article                                              |
| `complexity` | `ArticleComplexity!`    | Complexity level                                                   |
| `rating`     | `Rating!`               | Aggregate rating                                                   |
| `myVote`     | `Boolean`               | Your vote: `true` up, `false` down, `null` none or anonymous       |
| `tags`       | `[String!]!`            | Article tags                                                       |
| `references` | `[ScienceArtMetadata]`  | Linked scientific references                                       |
| `comments`   | `PagedComments!`        | Paginated comments (args: `page`, `size`, `sortBy?`, `ascending?`) |

#### `User`

| Field   | Type      | Description       |
|---------|-----------|-------------------|
| `id`    | `ID!`     | Unique identifier |
| `name`  | `String!` | Display name      |
| `email` | `String`  | Email address; `null` unless it is you or you are an admin |
| `role`  | `Role!`   | User role         |

#### `Comment`

| Field        | Type      | Description                                 |
|--------------|-----------|---------------------------------------------|
| `id`         | `ID!`     | Unique identifier                           |
| `content`    | `String!` | Comment text                                |
| `user`       | `User!`   | Author of the comment                       |
| `datePosted` | `String!` | Date the comment was posted                 |
| `editedAt`   | `String`  | Date the comment was last edited (nullable) |
| `rating`     | `Rating!` | Aggregate rating                            |
| `myVote`     | `Boolean` | Your vote: `true` up, `false` down, `null` none or anonymous |
| `parentComment` | `Comment` | Comment this one replies to (nullable)   |

#### `Rating`

| Field      | Type   | Description              |
|------------|--------|--------------------------|
| `positive` | `Int!` | Number of positive votes |
| `negative` | `Int!` | Number of negative votes |

#### `PagedArticles`

| Field           | Type          | Description                   |
|-----------------|---------------|-------------------------------|
| `content`       | `[Article!]!` | List of articles on this page |
| `page`          | `Int!`        | Current page number           |
| `size`          | `Int!`        | Page size                     |
| `totalElements` | `Int!`        | Total number of articles      |
| `totalPages`    | `Int!`        | Total number of pages         |

#### `PagedComments`

| Field           | Type          | Description                   |
|-----------------|---------------|-------------------------------|
| `content`       | `[Comment!]!` | List of comments on this page |
| `page`          | `Int!`        | Current page number           |
| `size`          | `Int!`        | Page size                     |
| `totalElements` | `Int!`        | Total number of comments      |
| `totalPages`    | `Int!`        | Total number of pages         |

#### `ScienceArtMetadata`

| Field         | Type                   | Description                       |
|---------------|------------------------|-----------------------------------|
| `doi`         | `String!`              | DOI identifier                    |
| `title`       | `String!`              | Paper title                       |
| `authors`     | `[String!]!`           | List of authors                   |
| `description` | `String`               | Abstract / description (nullable) |
| `url`         | `String!`              | URL to the paper                  |
| `references`  | `[ScienceArtMetadata]` | Nested references                 |

#### `ScientificArticlesGraph`

| Field   | Type                     | Description     |
|---------|--------------------------|-----------------|
| `nodes` | `[ScienceArtMetadata!]!` | Papers in graph |
| `edges` | `[Edge!]!`               | Citation edges  |

#### `Edge`

| Field    | Type      | Description              |
|----------|-----------|--------------------------|
| `first`  | `String!` | DOI of the source paper  |
| `second` | `String!` | DOI of the cited paper   |

#### `UserActionRequest`

| Field      | Type      | Description                                       |
|------------|-----------|---------------------------------------------------|
| `actionId` | `String!` | Unique action identifier                          |
| `type`     | `String!` | Action type (`EMAIL_CHANGE`, `PASSWORD_RESET`, …) |

#### `Message`

| Field      | Type      | Description                         |
|------------|-----------|-------------------------------------|
| `senderId` | `ID!`     | ID of the message sender            |
| `content`  | `String!` | Message text                        |
| `dateSent` | `String!` | Timestamp when the message was sent |

#### `ChatSessionInfo`

| Field              | Type      | Description                   |
|--------------------|-----------|-------------------------------|
| `corespondentName` | `String!` | Name of the other participant |
| `sessionId`        | `String!` | Session identifier            |

#### `AssetMetadata`

| Field       | Type      | Description                  |
|-------------|-----------|------------------------------|
| `id`        | `String!` | Asset identifier             |
| `name`      | `String!` | Asset file name              |
| `articleId` | `String!` | ID of the associated article |

### Enums

#### ArticleComplexity

`SIMPLE` | `INTERMEDIATE` | `COMPLEX`

#### Role

`STUDENT` | `PROFESSOR` | `ADMIN` | `USER`
