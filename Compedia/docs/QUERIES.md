# GraphQL Queries & Mutations

All examples target `http://localhost:8080/graphql` (POST, `Content-Type: application/json`).

---

## Queries

### `subjects` — list all subjects

```graphql
query {
  subjects {
    id
    name
  }
}
```

**Response**
```json
{
  "data": {
    "subjects": [
      { "id": "1", "name": "Mathematics" },
      { "id": "2", "name": "Physics" }
    ]
  }
}
```

---

### `articles` — paginated list of articles

Arguments:

| Argument | Type | Required | Description |
|----------|------|----------|-------------|
| `page` | `Int` | ✅ | Zero-based page index |
| `size` | `Int` | ✅ | Number of articles per page |
| `search` | `String` | ❌ | Full-text search term |
| `complexity` | `String` | ❌ | Filter by complexity (`SIMPLE`, `INTERMEDIATE`, `COMPLEX`) |
| `subject` | `String` | ❌ | Filter by subject name |
| `sortBy` | `String` | ❌ | Field to sort by (e.g. `"datePosted"`, `"title"`) |
| `ascending` | `Boolean` | ❌ | Sort direction; defaults to `true` when `sortBy` is set |

```graphql
query GetArticles($page: Int!, $size: Int!, $search: String, $complexity: String, $subject: String, $sortBy: String, $ascending: Boolean) {
  articles(page: $page, size: $size, search: $search, complexity: $complexity, subject: $subject, sortBy: $sortBy, ascending: $ascending) {
    page
    size
    totalElements
    totalPages
    content {
      id
      title
      content
      datePosted
      complexity
      subject {
        id
        name
      }
      author {
        id
        name
        email
        role
      }
      rating {
        positive
        negative
      }
    }
  }
}
```

**Variables**
```json
{
  "page": 0,
  "size": 10,
  "sortBy": "datePosted",
  "ascending": false
}
```

**Response**
```json
{
  "data": {
    "articles": {
      "page": 0,
      "size": 10,
      "totalElements": 42,
      "totalPages": 5,
      "content": [
        {
          "id": "article-uuid",
          "title": "Introduction to Calculus",
          "content": "...",
          "datePosted": "2026-03-07T10:00:00",
          "complexity": "SIMPLE",
          "subject": { "id": "1", "name": "Mathematics" },
          "author": { "id": "user-uuid", "name": "Jane Doe", "email": "jane@example.com", "role": "PROFESSOR" },
          "rating": { "positive": 12, "negative": 2 }
        }
      ]
    }
  }
}
```

---

### `article` — single article by ID

Arguments:

| Argument | Type | Required |
|----------|------|----------|
| `id` | `String` | ✅ |

```graphql
query GetArticle($id: String!) {
  article(id: $id) {
    id
    title
    content
    datePosted
    complexity
    subject {
      id
      name
    }
    author {
      id
      name
      email
      role
    }
    rating {
      positive
      negative
    }
    comments(page: 0, size: 5, sortBy: "datePosted", ascending: false) {
      page
      size
      totalElements
      totalPages
      content {
        id
        content
        datePosted
        editedAt
        user {
          id
          name
        }
        rating {
          positive
          negative
        }
      }
    }
  }
}
```

**Variables**
```json
{ "id": "article-uuid" }
```

---

### `comments` — paginated comments for an article

Arguments:

| Argument | Type | Required | Description |
|----------|------|----------|-------------|
| `articleId` | `String` | ✅ | ID of the article |
| `page` | `Int` | ✅ | Zero-based page index |
| `size` | `Int` | ✅ | Number of comments per page |
| `sortBy` | `String` | ❌ | Field to sort by (e.g. `"datePosted"`) |
| `ascending` | `Boolean` | ❌ | Sort direction |

```graphql
query GetComments($articleId: String!, $page: Int!, $size: Int!, $sortBy: String, $ascending: Boolean) {
  comments(articleId: $articleId, page: $page, size: $size, sortBy: $sortBy, ascending: $ascending) {
    page
    size
    totalElements
    totalPages
    content {
      id
      content
      datePosted
      editedAt
      user {
        id
        name
        role
      }
      rating {
        positive
        negative
      }
    }
  }
}
```

**Variables**
```json
{
  "articleId": "article-uuid",
  "page": 0,
  "size": 10,
  "sortBy": "datePosted",
  "ascending": true
}
```

---

### `complexities` — list all complexity enum values

```graphql
query {
  complexities
}
```

**Response**
```json
{
  "data": {
    "complexities": ["SIMPLE", "INTERMEDIATE", "COMPLEX"]
  }
}
```

---

### `chatSessions` — chat sessions for a user

Arguments:

| Argument | Type | Required |
|----------|------|----------|
| `userId` | `ID` | ✅ |

```graphql
query GetChatSessions($userId: ID!) {
  chatSessions(userId: $userId) {
    sessionId
    corespondentName
  }
}
```

**Variables**
```json
{ "userId": "user-uuid" }
```

**Response**
```json
{
  "data": {
    "chatSessions": [
      { "sessionId": "session-abc", "corespondentName": "AI Assistant" }
    ]
  }
}
```

---

### `chatHistory` — messages in a session

Arguments:

| Argument | Type | Required |
|----------|------|----------|
| `sessionId` | `String` | ✅ |

```graphql
query GetChatHistory($sessionId: String!) {
  chatHistory(sessionId: $sessionId) {
    senderId
    content
    dateSent
  }
}
```

**Variables**
```json
{ "sessionId": "session-abc" }
```

**Response**
```json
{
  "data": {
    "chatHistory": [
      { "senderId": "user-uuid", "content": "Hello!", "dateSent": "2026-03-07T12:00:00" },
      { "senderId": "ai", "content": "Hi, how can I help?", "dateSent": "2026-03-07T12:00:01" }
    ]
  }
}
```

---

### `allChatSessions` — list every session ID *(dev/testing only)*

```graphql
query {
  allChatSessions
}
```

**Response**
```json
{
  "data": {
    "allChatSessions": ["session-abc", "session-xyz"]
  }
}
```

---

## Mutations

### `addArticle` — create a new article

Arguments:

| Argument | Type | Required | Description |
|----------|------|----------|-------------|
| `title` | `String` | ✅ | Article title |
| `content` | `String` | ✅ | Article body |
| `authorId` | `String` | ✅ | ID of the author (`User`) |
| `subjectId` | `Int` | ✅ | ID of the subject |
| `complexity` | `String` | ✅ | `SIMPLE` \| `INTERMEDIATE` \| `COMPLEX` |

```graphql
mutation AddArticle($title: String!, $content: String!, $authorId: String!, $subjectId: Int!, $complexity: String!) {
  addArticle(title: $title, content: $content, authorId: $authorId, subjectId: $subjectId, complexity: $complexity)
}
```

**Variables**
```json
{
  "title": "Introduction to Calculus",
  "content": "Calculus is the branch of mathematics...",
  "authorId": "user-uuid",
  "subjectId": 1,
  "complexity": "SIMPLE"
}
```

**Response** — returns the new article's ID
```json
{ "data": { "addArticle": "new-article-uuid" } }
```

---

### `editArticle` — update an existing article

Arguments:
| Argument | Type | Required |
|----------|------|----------|
| `articleId` | `ID` | ✅ |
| `title` | `String` | ❌ |
| `content` | `String` | ❌ |
| `complexity` | `String` | ❌ |

```graphql
mutation EditArticle($articleId: ID!, $title: String, $content: String, $complexity: String) {
  editArticle(articleId: $articleId, title: $title, content: $content, complexity: $complexity) {
    id
    title
    content
    complexity
    datePosted
  }
}
```

**Variables**
```json
{
  "articleId": "article-uuid",
  "title": "Updated Title",
  "content": "Updated content...",
  "complexity": "INTERMEDIATE"
}
```

---

### `deleteArticle` — delete an article

Arguments:
| Argument | Type | Required |
|----------|------|----------|
| `articleId` | `ID` | ✅ |

```graphql
mutation DeleteArticle($articleId: ID!) {
  deleteArticle(articleId: $articleId)
}
```

**Variables**
```json
{ "articleId": "article-uuid" }
```

**Response**
```json
{ "data": { "deleteArticle": true } }
```

---

### `rateArticle` — upvote or downvote an article

Arguments:

| Argument | Type | Required | Description |
|----------|------|----------|-------------|
| `articleId` | `ID` | ✅ | |
| `userId` | `String` | ✅ | |
| `positive` | `Boolean` | ✅ | `true` = upvote, `false` = downvote |

```graphql
mutation RateArticle($articleId: ID!, $userId: String!, $positive: Boolean!) {
  rateArticle(articleId: $articleId, userId: $userId, positive: $positive)
}
```

**Variables**
```json
{
  "articleId": "article-uuid",
  "userId": "user-uuid",
  "positive": true
}
```

**Response** — returns a status message string
```json
{ "data": { "rateArticle": "Rating added" } }
```

---

### `addComment` — add a comment to an article

Arguments:
| Argument | Type | Required |
|----------|------|----------|
| `articleId` | `ID` | ✅ |
| `content` | `String` | ✅ |
| `userId` | `ID` | ✅ |

```graphql
mutation AddComment($articleId: ID!, $content: String!, $userId: ID!) {
  addComment(articleId: $articleId, content: $content, userId: $userId)
}
```

**Variables**
```json
{
  "articleId": "article-uuid",
  "content": "Great article!",
  "userId": "user-uuid"
}
```

**Response** — returns the new comment's ID
```json
{ "data": { "addComment": 42 } }
```

---

### `editComment` — edit a comment's content

Arguments:

| Argument | Type | Required |
|----------|------|----------|
| `commentId` | `Int` | ✅ |
| `newContent` | `String` | ✅ |

```graphql
mutation EditComment($commentId: Int!, $newContent: String!) {
  editComment(commentId: $commentId, newContent: $newContent) {
    id
    content
    editedAt
    user {
      id
      name
    }
  }
}
```

**Variables**
```json
{
  "commentId": 42,
  "newContent": "Updated comment text."
}
```

---

### `deleteComment` — delete a comment

Arguments:

| Argument | Type | Required |
|----------|------|----------|
| `commentId` | `ID` | ✅ |

```graphql
mutation DeleteComment($commentId: ID!) {
  deleteComment(commentId: $commentId)
}
```

**Variables**
```json
{ "commentId": "42" }
```

**Response**
```json
{ "data": { "deleteComment": true } }
```

---

### `rateComment` — upvote or downvote a comment

Arguments:

| Argument | Type | Required | Description |
|----------|------|----------|-------------|
| `commentId` | `Int` | ✅ | |
| `userId` | `ID` | ✅ | |
| `positive` | `Boolean` | ✅ | `true` = upvote, `false` = downvote |

```graphql
mutation RateComment($commentId: Int!, $userId: ID!, $positive: Boolean!) {
  rateComment(commentId: $commentId, userId: $userId, positive: $positive)
}
```

**Variables**
```json
{
  "commentId": 42,
  "userId": "user-uuid",
  "positive": false
}
```

**Response** — returns the new total positive rating count
```json
{ "data": { "rateComment": 7 } }
```

---

### `uploadAssetMetadata` — register asset metadata for an article

> Use this **after** uploading the file via `POST /api/v1/articles/assets` to link the stored asset to an article.

Arguments:

| Argument | Type | Required |
|----------|------|----------|
| `id` | `String` | ✅ |
| `name` | `String` | ✅ |
| `articleId` | `String` | ✅ |

```graphql
mutation UploadAssetMetadata($id: String!, $name: String!, $articleId: String!) {
  uploadAssetMetadata(id: $id, name: $name, articleId: $articleId)
}
```

**Variables**
```json
{
  "id": "asset-uuid",
  "name": "diagram.png",
  "articleId": "article-uuid"
}
```

**Response** — returns the asset ID
```json
{ "data": { "uploadAssetMetadata": "asset-uuid" } }
```
