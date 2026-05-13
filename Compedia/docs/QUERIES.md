# GraphQL Queries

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

| Argument     | Type      | Required | Description                                                |
|--------------|-----------|----------|------------------------------------------------------------|
| `page`       | `Int`     | ✅        | Zero-based page index                                      |
| `size`       | `Int`     | ✅        | Number of articles per page                                |
| `search`     | `String`  | ❌        | Full-text search term                                      |
| `complexity` | `String`  | ❌        | Filter by complexity (`SIMPLE`, `INTERMEDIATE`, `COMPLEX`) |
| `subject`    | `String`  | ❌        | Filter by subject name                                     |
| `sortBy`     | `String`  | ❌        | Field to sort by (e.g. `"datePosted"`, `"title"`)          |
| `ascending`  | `Boolean` | ❌        | Sort direction; defaults to `true` when `sortBy` is set    |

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
      tags
      references {
        doi
        title
        authors
        description
        url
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
          "rating": { "positive": 12, "negative": 2 },
          "tags": ["calculus", "basics"],
          "references": [
            {
              "doi": "10.30657/pea.2025.31.37",
              "title": "Comparative analysis of boiling heat transfer on surfaces modified with thermal and mechanical techniques",
              "authors": ["Łukasz J. Orman", "Norbert Radek", "Stanislav Honus", "Jacek Pietraszek"],
              "description": "Microstructural coatings enable large heat fluxes to be exchanged during nucleate boiling...",
              "url": "https://reference-global.com/article/10.30657/pea.2025.31.37"
            }
          ]
        }
      ]
    }
  }
}
```

---

### `article` — single article by ID

Arguments:

| Argument | Type     | Required |
|----------|----------|----------|
| `id`     | `String` | ✅        |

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
    tags
    references {
      doi
      title
      authors
      description
      url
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

### `scienceArticleMetadata` — DOI metadata for a scientific article

Arguments:

| Argument | Type     | Required | Description                   |
|----------|----------|----------|-------------------------------|
| `doi`    | `String` | ✅        | DOI of the article to resolve |

```graphql
query GetScienceArticleMetadata($doi: String!) {
  scienceArticleMetadata(doi: $doi) {
    doi
    title
    description
    authors
    url
  }
}
```

**Variables**
```json
{ "doi": "10.30657/pea.2025.31.37" }
```

**Response**
```json
{
  "data": {
    "scienceArticleMetadata": {
      "doi": "10.30657/pea.2025.31.37",
      "title": "Comparative analysis of boiling heat transfer on surfaces modified with thermal and mechanical techniques",
      "description": "Microstructural coatings enable large heat fluxes to be exchanged during nucleate boiling...",
      "authors": ["Łukasz J. Orman", "Norbert Radek", "Stanislav Honus", "Jacek Pietraszek"],
      "url": "https://reference-global.com/article/10.30657/pea.2025.31.37"
    }
  }
}
```

---

### `comments` — paginated comments for an article

Arguments:

| Argument    | Type      | Required | Description                            |
|-------------|-----------|----------|----------------------------------------|
| `articleId` | `String`  | ✅        | ID of the article                      |
| `page`      | `Int`     | ✅        | Zero-based page index                  |
| `size`      | `Int`     | ✅        | Number of comments per page            |
| `sortBy`    | `String`  | ❌        | Field to sort by (e.g. `"datePosted"`) |
| `ascending` | `Boolean` | ❌        | Sort direction                         |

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
| `userId` | `ID` | ✅        |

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

| Argument    | Type     | Required |
|-------------|----------|----------|
| `sessionId` | `String` | ✅        |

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

