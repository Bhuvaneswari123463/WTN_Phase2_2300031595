# Exercise 21: Routing Transitions and NodeJS

## Objective
Implement nested & dynamic React routing (`/students/:id`) and build Node.js HTTP/JSON servers with Buffers, Streams, and File System operations.

## Problem Statement
- **React**: Nested routing, dynamic routing using student ID, page navigation (`react-routing/`).
- **Node.js**: HTTP server, Node modules, npm, Buffers, Streams, File System, JSON student API (`nodejs-labs/`).

## Implementation Approach
- `react-routing/`: React Router nested `<Outlet />` + `useParams()`.
- `nodejs-labs/`: `server.mjs` HTTP JSON API, `buffers-streams.mjs`, and `server.test.mjs`.

## Steps to Execute
```powershell
cd react-routing && npm install && npm run build
cd ../nodejs-labs && npm test
```

## Sample Input
`GET http://localhost:3000/students` and `GET http://localhost:3000/students/101`

## Verified Output
- `nodejs-labs`: `npm test` passed (`1 passed`, Buffer & Stream output verified).
- `react-routing`: `npm run build` succeeded.
