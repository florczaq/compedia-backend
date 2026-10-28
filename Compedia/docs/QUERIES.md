# GraphQL Queries

All examples target `http://localhost:8080/graphql` (POST, `Content-Type: application/json`).

`myVote` fields are `null` for anonymous requests. `email` on `User` is only returned for the signed-in user and for
admins, and is `null` for everyone else.

Endpoints marked **🔒 Auth required** need a valid JWT access token in the `Authorization: Bearer <token>` header.

---

## Articles

### `articles` — paginated list of articles

Arguments:

| Argument     | Type      | Required | Description                                                |
|--------------|-----------|----------|------------------------------------------------------------|
| `page`       | `Int`     | ✅        | Zero-based page index                                      |
| `size`       | `Int`     | ✅        | Number of articles per page                                |
| `search`     | `String`  | ❌        | Search term: matches title, content and tags; a tag is also found when the word is misspelled by one letter (wrong, missing, extra or swapped), in another case or in the plural (words of 5+ letters) |
| `complexity` | `String`  | ❌        | Filter by complexity (`SIMPLE`, `INTERMEDIATE`, `COMPLEX`) |
| `sortBy`     | `String`  | ❌        | Field to sort by (e.g. `"datePosted"`, `"title"`)          |
| `ascending`  | `Boolean` | ❌        | Sort direction; defaults to `true` when `sortBy` is set    |
| `tag`        | `String`  | ❌        | Only articles that have this tag (case-insensitive)        |
| `authorRole` | `Role`    | ❌        | Only articles written by authors with this role (`STUDENT`, `PROFESSOR`, `ADMIN`, `USER`) |

```graphql
query GetArticles($page: Int!, $size: Int!, $search: String, $complexity: String, $sortBy: String, $ascending: Boolean, $tag: String) {
  articles(page: $page, size: $size, search: $search, complexity: $complexity, sortBy: $sortBy, ascending: $ascending, tag: $tag) {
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
      myVote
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
          "author": { "id": "user-uuid", "name": "Jane Doe", "email": "jane@example.com", "role": "PROFESSOR" },
          "rating": { "positive": 12, "negative": 2 },
          "myVote": true,
          "tags": ["calculus", "basics"],
          "references": [
            {
              "doi": "10.30657/pea.2025.31.37",
              "title": "Comparative analysis of boiling heat transfer...",
              "authors": ["Łukasz J. Orman", "Norbert Radek"],
              "description": "Microstructural coatings enable large heat fluxes...",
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
    myVote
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
        myVote
        parentComment {
          id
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

### `tags` — all tags with the number of articles that have them

Most used first. Use it to build a tag list for browsing, then pass a tag to `articles(tag: ...)`.

Arguments:

| Argument | Type  | Required | Description                                  |
|----------|-------|----------|----------------------------------------------|
| `limit`  | `Int` | ❌        | Number of tags to return (default 100, max 500) |

```graphql
query GetTags($limit: Int) {
  tags(limit: $limit) {
    tag
    count
  }
}
```

**Response**
```json
{ "data": { "tags": [ { "tag": "cancer", "count": 3 }, { "tag": "nutrition", "count": 1 } ] } }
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
      myVote
      parentComment {
        id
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

### `scienceArticleGraph` — citation graph for a paper

Arguments:

| Argument | Type     | Required | Description                                    |
|----------|----------|----------|------------------------------------------------|
| `doi`    | `String` | ✅        | DOI of the root paper                          |
| `level`  | `Int`    | ✅        | Depth of the reference graph to traverse (resolved iteratively via Crossref/DataCite) |

```graphql
query GetScienceArticleGraph($doi: String!, $level: Int!) {
  scienceArticleGraph(doi: $doi, level: $level) {
    nodes {
      doi
      title
      authors
      description
      url
    }
    edges {
      first
      second
    }
  }
}
```

**Variables**
```json
{ "doi": "10.30657/pea.2025.31.37", "level": 2 }
```

**Response**
```json
{
  "data": {
    "scienceArticleGraph": {
      "nodes": [
        { "doi": "10.30657/pea.2025.31.37", "title": "...", "authors": ["..."], "description": "...", "url": "..." }
      ],
      "edges": [
        { "first": "10.30657/pea.2025.31.37", "second": "10.1000/xyz123" }
      ]
    }
  }
}
```

---

### `scienceArticleMetadata` — DOI metadata for a scientific article

Metadata is looked up via Crossref, falling back to DataCite.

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

## User Management

### `getCurrentUser` — get the currently authenticated user 🔒 Auth required

```graphql
query {
  getCurrentUser {
    id
    name
    email
    role
  }
}
```

**Response**
```json
{
  "data": {
    "getCurrentUser": {
      "id": "user-uuid",
      "name": "Jane Doe",
      "email": "jane@example.com",
      "role": "PROFESSOR"
    }
  }
}
```

---

### `getUserById` — get a user by ID

Arguments:

| Argument | Type     | Required |
|----------|----------|----------|
| `id`     | `String` | ✅        |

```graphql
query GetUserById($id: String!) {
  getUserById(id: $id) {
    id
    name
    email
    role
  }
}
```

**Variables**
```json
{ "id": "user-uuid" }
```

---

### `searchUsers` — find users by name, optionally by role

Case-insensitive substring match on the name, sorted by name. E-mail addresses are not searched. `page` defaults to `0`, `size` to `20` (max `100`).

| Argument | Type     | Required | Description                                     |
|----------|----------|----------|-------------------------------------------------|
| `search` | `String` | ❌        | Part of the name; empty matches everyone        |
| `role`   | `Role`   | ❌        | `STUDENT`, `PROFESSOR`, `ADMIN` or `USER`       |

```graphql
query SearchUsers($search: String, $role: Role) {
  searchUsers(search: $search, role: $role, page: 0, size: 20) {
    content { id name role }
    totalElements
    totalPages
  }
}
```

---

### `getActionDetails` — get details of a pending user action request

Arguments:

| Argument   | Type     | Required |
|------------|----------|----------|
| `actionId` | `String` | ✅        |

```graphql
query GetActionDetails($actionId: String!) {
  getActionDetails(actionId: $actionId) {
    actionId
    type
  }
}
```

**Variables**
```json
{ "actionId": "action-uuid" }
```

**Response**
```json
{
  "data": {
    "getActionDetails": {
      "actionId": "action-uuid",
      "type": "EMAIL_CHANGE"
    }
  }
}
```

---

### `requestUsersEmailChange` — request an email change 🔒 Auth required

Sends a verification email to the new address. Complete the change with the `changeUsersEmail` mutation.

Arguments:

| Argument | Type     | Required | Description   |
|----------|----------|----------|---------------|
| `email`  | `String` | ✅        | New email address |

```graphql
query RequestEmailChange($email: String!) {
  requestUsersEmailChange(email: $email)
}
```

**Variables**
```json
{ "email": "new@example.com" }
```

**Response**
```json
{ "data": { "requestUsersEmailChange": true } }
```

---

### `requestUsersPasswordChange` — request a password reset

Initiates the password-reset flow. Complete the change with the `changeUsersPassword` mutation.

```graphql
query {
  requestUsersPasswordChange
}
```

**Response**
```json
{ "data": { "requestUsersPasswordChange": true } }
```

---

## Follows

### `followers` / `following` — list who follows a user / who a user follows

Public. `page` defaults to `0`, `size` to `20` (max `100`), newest follow first. `email` is only visible to its owner and admins.

```graphql
query {
  followers(userId: "user-uuid", page: 0, size: 20) {
    content { id name followersCount isFollowing }
    page
    size
    totalElements
    totalPages
  }
}
```

`following(userId: ...)` has the same shape. `User` also exposes `followersCount`, `followingCount` and `isFollowing` (`null` for anonymous callers).

---

## Followed Tags

### `followedTags` — list the tags you follow 🔒 Auth required

Tags are stored lowercase, sorted alphabetically.

```graphql
query {
  followedTags
}
```

**Response**
```json
{ "data": { "followedTags": ["cancer", "nutrition"] } }
```

### `followedTagsFeed` — recent articles with any followed tag 🔒 Auth required

Newest first. `page` defaults to `0`, `size` to `20` (max `100`). Tag matching ignores case. Returns an empty page when no tags are followed.

```graphql
query {
  followedTagsFeed(page: 0, size: 20) {
    content { id title tags datePosted author { id name } }
    page
    size
    totalElements
    totalPages
  }
}
```

---

## Notifications

When a user you follow publishes an article (including via PDF import), a `NEW_ARTICLE` notification is created for you. Notifications are created asynchronously, shortly after the article is saved.

### `notifications` — list your notifications 🔒 Auth required

```graphql
query {
  notifications(page: 0, size: 20) {
    content {
      id
      type
      read
      dateCreated
      author { id name }
      article { id title }
    }
    page
    size
    totalElements
    totalPages
  }
}
```

### `unreadNotificationCount` — number of unread notifications 🔒 Auth required

```graphql
query {
  unreadNotificationCount
}
```

**Response**
```json
{ "data": { "unreadNotificationCount": 3 } }
```

---

## Chat

### `chatSessions` — your chat sessions 🔒 Auth required

Takes no arguments; returns the signed-in user's conversations, most recent first.

```graphql
query GetChatSessions {
  chatSessions {
    sessionId
    corespondentName
  }
}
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

### `chatSessionWith` — the conversation with a user 🔒 Auth required

Returns the one session id for you and `userId` (the two ids joined by `_` in sorted order), whether or not it has messages yet. Use it to open a chat and for the `SESSION_ID` header when sending. `BAD_REQUEST` for yourself, `NOT_FOUND` for an unknown user.

```graphql
query ChatSessionWith($userId: ID!) {
  chatSessionWith(userId: $userId) { sessionId corespondentName }
}
```

---

### `chatHistory` — messages in a session 🔒 Auth required

Newest first. `FORBIDDEN` unless you are one of the two participants.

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
