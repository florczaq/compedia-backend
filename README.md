# Compedia API

## What is Compedia?

It's an open-source application helping students and professors to share their knowledge and resources. It provides a
platform for users to create and share educational content, discuss topics, and collaborate on projects. The application
is designed to foster a community of learners and educators, making it easier for them to connect and share their
expertise.

## Features

<i>...to be added...</i>

## Installation

To install Compedia, follow these steps:

1. Clone the repository:

```bash
  git clone https://github.com/florczaq/compedia-backend
```

2. Navigate to the project directory:

```bash 
  cd compedia-backend
```

3. Run docker-compose to start the application:

```bash
  docker-compose up -d
```

4. The application will be available at `http://localhost:8080`.
5. To stop the application, run:

    <i>Add `-v` flag to remove volumes and start with an empty database</i> 
```bash
  docker-compose down
```
## REST API

| Method | Endpoint                            | Description                              |
|--------|-------------------------------------|------------------------------------------|
| `GET`  | `/`                                 | Welcome page                             |
| `GET`  | `/api/v1/articles/assets/{assetId}` | Retrieve an asset (image) by its ID      |
| `POST` | `/api/v1/articles/assets`           | Upload a new asset (multipart/form-data) |

Accepted asset types: `image/jpeg`, `image/png`, `image/gif`. The uploaded file must be sent as a multipart form-data
request with the file field named `file`. The response will contain the asset's unique ID, which can be used to retrieve
the asset later.

## WebSocket

The application uses STOMP over WebSocket for real-time chat.

| Destination                        | Direction       | Description                                        |
|------------------------------------|-----------------|----------------------------------------------------|
| `/app/chat`                        | Client → Server | Send a chat message (requires `SESSION_ID` header) |
| `/user/{sessionId}/queue/messages` | Server → Client | Receive messages for a session                     |

### Subscribing to messages

To receive messages for a specific chat session, clients must subscribe to the destination
`/user/{sessionId}/queue/messages`,
replacing `{sessionId}` with the actual session ID. This allows the server to send messages only to clients subscribed
to that session.

### Example: sending a chat message via STOMP (SockJS)

Connect to the WebSocket endpoint at `/api/chat` (SockJS is also supported). A `SESSION_ID` header identifying the
chat session must be sent with every message. The payload is a JSON object matching the `MessageDTO` structure.

```javascript
const socket = new SockJS('http://localhost:8080/api/chat');
const stompClient = Stomp.over(socket);

stompClient.connect({}, () => {
    // Subscribe to receive messages for this session
    stompClient.subscribe('/user/queue/messages', (frame) => {
        const message = JSON.parse(frame.body);
        console.log('Received:', message);
        // { senderId: "user-123", content: "Hello!", dateSent: "2026-03-07T12:00:00" }
    });

    // Send a message — SESSION_ID header is required
    stompClient.send('/app/chat', {SESSION_ID: 'your-session-id'}, JSON.stringify({
        senderId: 'user-123',
        content: 'Hello!',
        dateSent: null   // optional — server uses current time when null
    }));
});
```

## GraphQL API

- The GraphQL API is available at `http://localhost:8080/graphql`. You can use tools like Postman to
  interact with the API and test your queries and mutations.
- More queries examples avalible in [QUERIES.md](./Compedia/docs/QUERIES.md) file.
- More mutations examples available in [MUTATIONS.md](./Compedia/docs/MUTATIONS.md) file.

### Example Query

```graphql
query {
  articles(page: 1, size: 10, sortBy: "datePosted", ascending: false) {
    articles {
      id
      title
      author {
        name
      }
      complexity
      subject {
        name
      }
      rating {
        positive
        negative
      }
    }
    page
    size
    totalElements
    totalPages
  }
}
```

### Queries

| Query             | Arguments                                            | Returns                | Description                       |
|-------------------|------------------------------------------------------|------------------------|-----------------------------------|
| `subjects`        | —                                                    | `[Subject]!`           | List all subjects                 |
| `articles`        | `page`, `size`, `sortBy?`, `ascending?`              | `PagedArticles!`       | Paginated list of articles        |
| `article`         | `id: String!`                                        | `Article!`             | Get a single article by ID        |
| `comments`        | `articleId`, `page`, `size`, `sortBy?`, `ascending?` | `PagedComments!`       | Paginated comments for an article |
| `complexities`    | —                                                    | `[ArticleComplexity]!` | List all complexity enum values   |
| `chatSessions`    | `userId: ID!`                                        | `[ChatSessionInfo!]!`  | Get chat sessions for a user      |
| `chatHistory`     | `sessionId: String!`                                 | `[Message!]!`          | Get message history for a session |
| `allChatSessions` | —                                                    | `[String!]!`           | List all session IDs              |

### Mutations

| Mutation              | Arguments                                                 | Returns    | Description                            |
|-----------------------|-----------------------------------------------------------|------------|----------------------------------------|
| `addArticle`          | `title`, `content`, `authorId`, `subjectId`, `complexity` | `String!`  | Create a new article, returns its ID   |
| `editArticle`         | `articleId`, `title`, `content`, `complexity`             | `Article!` | Edit an existing article               |
| `deleteArticle`       | `articleId: ID!`                                          | `Boolean!` | Delete an article                      |
| `addComment`          | `articleId`, `content`, `userId`                          | `Int!`     | Add a comment to an article            |
| `editComment`         | `commentId`, `newContent`                                 | `Comment!` | Edit an existing comment               |
| `deleteComment`       | `commentId: ID!`                                          | `Boolean!` | Delete a comment                       |
| `rateArticle`         | `articleId`, `userId`, `positive`                         | `String!`  | Rate an article                        |
| `rateComment`         | `commentId`, `userId`, `positive`                         | `Int!`     | Rate a comment                         |
| `uploadAssetMetadata` | `id`, `name`, `articleId`                                 | `String`   | Register asset metadata for an article |

### Schema Objects

#### `Article`

| Field        | Type                 | Description                                                        |
|--------------|----------------------|--------------------------------------------------------------------|
| `id`         | `ID!`                | Unique identifier                                                  |
| `title`      | `String!`            | Article title                                                      |
| `content`    | `String!`            | Article body content                                               |
| `datePosted` | `String!`            | Date the article was posted                                        |
| `author`     | `User!`              | Author of the article                                              |
| `complexity` | `ArticleComplexity!` | Complexity level                                                   |
| `subject`    | `Subject!`           | Subject the article belongs to                                     |
| `rating`     | `Rating!`            | Aggregate rating                                                   |
| `comments`   | `PagedComments!`     | Paginated comments (args: `page`, `size`, `sortBy?`, `ascending?`) |

#### `User`

| Field   | Type      | Description       |
|---------|-----------|-------------------|
| `id`    | `ID!`     | Unique identifier |
| `name`  | `String!` | Display name      |
| `email` | `String!` | Email address     |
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

#### `Subject`

| Field  | Type      | Description       |
|--------|-----------|-------------------|
| `id`   | `ID!`     | Unique identifier |
| `name` | `String!` | Subject name      |

#### `Rating`

| Field      | Type   | Description              |
|------------|--------|--------------------------|
| `positive` | `Int!` | Number of positive votes |
| `negative` | `Int!` | Number of negative votes |

#### `PagedArticles`

| Field           | Type          | Description                   |
|-----------------|---------------|-------------------------------|
| `articles`      | `[Article!]!` | List of articles on this page |
| `page`          | `Int!`        | Current page number           |
| `size`          | `Int!`        | Page size                     |
| `totalElements` | `Int!`        | Total number of articles      |
| `totalPages`    | `Int!`        | Total number of pages         |

#### `PagedComments`

| Field           | Type          | Description                   |
|-----------------|---------------|-------------------------------|
| `comments`      | `[Comment!]!` | List of comments on this page |
| `page`          | `Int!`        | Current page number           |
| `size`          | `Int!`        | Page size                     |
| `totalElements` | `Int!`        | Total number of comments      |
| `totalPages`    | `Int!`        | Total number of pages         |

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
