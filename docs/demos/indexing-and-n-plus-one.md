# Demo: indexing and the N+1 problem

Both demos run against order-service's own database. Seed first:

```bash
curl -X POST 'localhost:8082/demo/seed?users=100&ordersPerUser=50'   # 5000 orders
```

## N+1

`GET /demo/n-plus-one?users=25` counts orders per user two ways:

- **naive**: one `findByUserId` query per user: 25 queries.
- **optimized**: one `GROUP BY` query for all users: 1 query.

Response includes query counts and elapsed milliseconds for both. The naive loop is the classic N+1 pattern: 1 query to get the users, then N more, one per user. The fix here is a grouped aggregate query; when you actually need related entities, the equivalent fixes are `JOIN FETCH` / `EntityGraph`.

## Indexing

`GET /demo/index-comparison?userId=1&lookups=50` drops `idx_orders_user_id`, times 50 paginated lookups, recreates the index, and times them again. It returns both timings and the `EXPLAIN` plan for each run: look for `Seq Scan on orders` without the index and `Index Scan using idx_orders_user_id` with it.

Talking points:

- Without an index on `user_id`, every "orders for this user" query scans the whole table: cost grows with total rows, not with the user's rows.
- The index was added in migration `V2__index_orders_user_id.sql`, separately from table creation, to mirror how indexes usually land: after production data shows which lookups are hot.
- Indexes are not free: this one makes every order insert a little more expensive and takes disk. You add it because reads by user dominate.
