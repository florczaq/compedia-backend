# GraphQL Mutations

All examples target `http://localhost:8080/graphql` (POST, `Content-Type: application/json`).

---

## `addArticle` — create a new article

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
  addArticle(title: $title, content: $content, authorId: $authorId, subjectId: $subjectId, complexity: $complexity) {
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

**Response** — returns the newly created `Article`
```json
{
  "data": {
    "addArticle": {
      "id": "new-article-uuid",
      "title": "Introduction to Calculus",
      "content": "Calculus is the branch of mathematics...",
      "datePosted": "2026-03-09T10:00:00",
      "complexity": "SIMPLE",
      "subject": { "id": "1", "name": "Mathematics" },
      "author": { "id": "user-uuid", "name": "Jane Doe", "email": "jane@example.com", "role": "PROFESSOR" },
      "rating": { "positive": 0, "negative": 0 }
    }
  }
}
```

---

## `editArticle` — update an existing article

Arguments:

| Argument | Type | Required | Description |
|----------|------|----------|-------------|
| `articleId` | `ID` | ✅ | ID of the article to edit |
| `title` | `String` | ❌ | New title |
| `content` | `String` | ❌ | New body content |
| `complexity` | `String` | ❌ | `SIMPLE` \| `INTERMEDIATE` \| `COMPLEX` |

```graphql
mutation EditArticle($articleId: ID!, $title: String, $content: String, $complexity: String) {
  editArticle(articleId: $articleId, title: $title, content: $content, complexity: $complexity) {
    id
    title
    content
    complexity
    datePosted
    author {
      id
      name
    }
    subject {
      id
      name
    }
    rating {
      positive
      negative
    }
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

**Response**
```json
{
  "data": {
    "editArticle": {
      "id": "article-uuid",
      "title": "Updated Title",
      "content": "Updated content...",
      "complexity": "INTERMEDIATE",
      "datePosted": "2026-03-07T10:00:00",
      "author": { "id": "user-uuid", "name": "Jane Doe" },
      "subject": { "id": "1", "name": "Mathematics" },
      "rating": { "positive": 12, "negative": 2 }
    }
  }
}
```

---

## `deleteArticle` — delete an article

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

## `rateArticle` — upvote or downvote an article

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

## `addComment` — add a comment to an article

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

## `editComment` — edit a comment's content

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
```

**Variables**
```json
{
  "commentId": 42,
  "newContent": "Updated comment text."
}
```

**Response**
```json
{
  "data": {
    "editComment": {
      "id": "42",
      "content": "Updated comment text.",
      "datePosted": "2026-03-07T09:00:00",
      "editedAt": "2026-03-07T12:30:00",
      "user": { "id": "user-uuid", "name": "Jane Doe", "role": "STUDENT" },
      "rating": { "positive": 3, "negative": 0 }
    }
  }
}
```

---

## `deleteComment` — delete a comment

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

## `rateComment` — upvote or downvote a comment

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

## `uploadAssetMetadata` — register asset metadata for an article

> Use this **after** uploading the binary file via `POST /api/v1/articles/assets` to link the stored asset to an article.

Arguments:

| Argument | Type | Required | Description |
|----------|------|----------|-------------|
| `id` | `String` | ✅ | Asset ID returned by the REST upload endpoint |
| `name` | `String` | ✅ | Display name of the asset file |
| `articleId` | `String` | ✅ | ID of the article this asset belongs to |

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

