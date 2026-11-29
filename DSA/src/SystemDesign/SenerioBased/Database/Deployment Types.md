A service is unavailable during deployment. How do you ensure zero downtime?

Zero-downtime deployment means releasing a new version of an application without making the application unavailable to users.

During deployment, users should continue sending requests, reading data, creating orders, making payments, and performing other operations without experiencing service interruptions.

The main idea is that we should not stop the existing application before the new version is ready to handle traffic.

Instead, we start the new version, verify that it is healthy, gradually move traffic to it, and then safely remove the old version.

For example:

Assume we have an application running with three instances:

- Instance A: Version 1
- Instance B: Version 1
- Instance C: Version 1

Now we want to deploy Version 2.

A simple but risky deployment would be:

1. Stop all three instances running Version 1.
2. Download and install Version 2.
3. Start the application again.
4. Wait until it becomes ready.

During this process, no instance is available to handle user requests. Users may receive HTTP 502, 503, or connection errors.

To prevent this, we use deployment strategies such as rolling deployment, blue-green deployment, and canary deployment.

1. Rolling Deployment

Rolling deployment replaces old application instances with new instances gradually instead of replacing everything at once.

Suppose we have three instances running Version 1:

- Instance A: Version 1
- Instance B: Version 1
- Instance C: Version 1

We want to deploy Version 2.

The deployment process works like this:

Step 1: Keep all existing instances running.

All three instances continue handling user requests.

Step 2: Start a new instance with Version 2.

Before stopping any old instance, we make sure the new instance is ready.

Now:

- Instance A: Version 1
- Instance B: Version 1
- Instance C: Version 1
- Instance D: Version 2

Step 3: Check the health of Instance D.

We verify that:
- The application has started successfully.
- The database connection works.
- Required dependencies are available.
- The health-check endpoint returns success.
- The application can handle requests.

Step 4: Add Instance D to the load balancer.

The load balancer can now send requests to the new instance.

Step 5: Stop sending new requests to Instance A.

Instance A is removed from the load balancer, but existing requests are allowed to finish.

This process is called connection draining.

Step 6: Stop Instance A after its active requests finish.

Now Instance A can be safely terminated.

Step 7: Repeat the process for the remaining old instances.

Eventually:

- Instance A: Version 2
- Instance B: Version 2
- Instance C: Version 2

All instances now run Version 2.

The application remains available because we never remove all healthy instances simultaneously.

Important considerations:

- Always maintain enough healthy instances to handle incoming traffic.
- Start a replacement instance before removing an old one.
- Use readiness checks before sending traffic to a new instance.
- Use connection draining to allow existing requests to complete.
- Monitor error rates, response times, and CPU and memory usage during deployment.

One important configuration is the maximum unavailable instance count.

For example, if we have three instances and configure a deployment to allow zero unavailable instances, the deployment system must ensure that a replacement becomes ready before an old instance is removed.

The deployment platform must also have enough capacity to create the replacement instance.

Rolling deployment is commonly supported by Kubernetes, AWS deployment services, and other container orchestration platforms.

2. Blue-Green Deployment

Blue-green deployment uses two separate environments:

- Blue environment: Currently running production version.
- Green environment: New version that we want to deploy.

Suppose Blue is running Version 1.

All production traffic currently goes to Blue.

Step 1: Keep Blue running.

Blue handles all incoming user requests.

Step 2: Deploy Version 2 to Green.

We start a completely separate environment with the new application version.

Now:

- Blue: Version 1
- Green: Version 2

Step 3: Test Green before exposing it to users.

We perform:
- Health checks.
- API testing.
- Database connectivity checks.
- Integration testing.
- Basic performance testing.

Step 4: Switch production traffic from Blue to Green.

The load balancer or routing layer changes its destination.

Before:

Users → Load Balancer → Blue (Version 1)

After:

Users → Load Balancer → Green (Version 2)

Step 5: Keep Blue available temporarily.

If Version 2 causes unexpected problems, we can redirect traffic back to Blue.

This is called rollback.

Step 6: Remove Blue after confirming that Green is stable.

Now Green becomes the active production environment.

Advantages:

- Fast traffic switching.
- Easy rollback.
- New version can be tested before receiving production traffic.
- Old version remains available during the initial release.

Disadvantages:

- Requires additional infrastructure capacity because two environments exist simultaneously.
- Database changes can make rollback difficult.
- Both versions may temporarily need to work with the same database.

Example:

Suppose Version 1 uses a database column called full_name.

Version 2 changes the application to use first_name and last_name.

If we immediately delete full_name, Version 1 may stop working when we roll back.

Therefore, database changes must be designed to support both versions during the deployment transition.

3. Canary Deployment

Canary deployment releases the new version to a small percentage of users first.

Instead of immediately sending all traffic to Version 2, we gradually increase its traffic after checking its behavior.

Suppose we have 10,000 users.

Step 1: Deploy Version 2.

Keep Version 1 running normally.

Step 2: Send 1% of traffic to Version 2.

For example:

- 99% traffic → Version 1
- 1% traffic → Version 2

Step 3: Monitor Version 2.

We check:
- HTTP 5xx error rate.
- API response time.
- CPU and memory usage.
- Application exceptions.
- Business metrics such as successful payments and order creation.

Step 4: Increase traffic gradually if everything is healthy.

For example:

- Stage 1: 1% traffic to Version 2.
- Stage 2: 5% traffic to Version 2.
- Stage 3: 20% traffic to Version 2.
- Stage 4: 50% traffic to Version 2.
- Stage 5: 100% traffic to Version 2.

Step 5: Roll back if problems appear.

Suppose Version 2 produces a high payment failure rate.

We immediately stop routing traffic to Version 2 and send it back to Version 1.

The existing production version continues serving users.

Advantages:

- Limits the impact of bugs.
- Tests the new version with real production traffic.
- Helps detect performance and compatibility issues.
- Allows gradual traffic migration.

Disadvantages:

- Requires traffic-routing capabilities.
- Requires good monitoring and automated rollback conditions.
- Users may temporarily receive different application versions.

4. Load Balancer

A load balancer is an important component in zero-downtime deployments.

It distributes incoming requests across multiple healthy application instances.

For example:

Users
|
v
Load Balancer
|
|---- Instance A (Version 1)
|
|---- Instance B (Version 1)
|
|---- Instance C (Version 2)

If Instance A becomes unavailable during deployment, the load balancer should stop sending new requests to it.

The remaining healthy instances continue handling traffic.

Health checks:

The load balancer periodically checks whether application instances are healthy.

For example, our Node.js application can expose:

GET /health

Example response:

{
"status": "ok"
}

However, a simple health endpoint is not always sufficient.

We can separate health checks into:

- Liveness check: Determines whether the application process is alive and should continue running.
- Readiness check: Determines whether the application is ready to receive production traffic.

For example, an application may be running but still connecting to MongoDB or loading configuration.

In that situation:

- Liveness check: Success.
- Readiness check: Failure.

The load balancer should not send production traffic to an instance until its readiness check succeeds.

In Kubernetes, readiness probes are particularly important because they control whether a pod is considered ready to receive traffic through its service.

5. Graceful Shutdown and Connection Draining

One common deployment problem occurs when an application is terminated while it is still processing requests.

Suppose a user is making a payment.

The request reaches Instance A.

At the same time, a deployment begins and Instance A is stopped.

The user may receive a connection error even though the payment operation was already being processed.

To prevent this, we implement graceful shutdown.

The process works as follows:

Step 1: Receive a shutdown signal.

For example, Kubernetes or another deployment system sends SIGTERM to the application.

Step 2: Stop accepting new requests.

The instance should become unavailable for new traffic.

Step 3: Allow existing requests to finish.

Requests that are already being processed should get sufficient time to complete.

Step 4: Close database connections and other resources.

For example:
- MongoDB connections.
- Redis connections.
- Kafka consumers.
- Background workers.
- HTTP server connections.

Step 5: Exit the process.
The application terminates only after completing its shutdown procedure or reaching its configured timeout.

Example in Node.js:
const server = app.listen(3000);

process.on("SIGTERM", async () => {
console.log("Shutdown signal received");

// Stop accepting new connections.
server.close(async () => {
try {
// Close database connections.
await mongoose.connection.close();

      // Close Redis and other resources.
      await redis.quit();

      console.log("Graceful shutdown completed");
      process.exit(0);
    } catch (error) {
      console.error("Shutdown error:", error);
      process.exit(1);
    }
});
});

This is a simplified example. In a production application, we should also:

- Mark the instance as not ready before draining it.
- Configure a suitable shutdown timeout.
- Handle long-running requests carefully.
- Stop background jobs from accepting new work.
- Close Kafka consumers and other resources properly.
- Handle repeated shutdown signals safely.

Graceful shutdown prevents requests from being interrupted unnecessarily during deployments.

6. Database Migration Compatibility
Application deployment is not only about replacing application instances.
Database schema changes can also cause downtime.

Suppose Version 1 expects a column named user_name.
We deploy Version 2, which expects a new column named full_name.

If we rename or delete user_name immediately, old instances may fail because they still expect the previous column.
This becomes especially dangerous during rolling deployments because Version 1 and Version 2 may run simultaneously.

We solve this using backward-compatible database migrations.
A common approach is called the expand-and-contract pattern.

Example:

Initially:

users
- id
- user_name

We want to replace user_name with full_name.

Phase 1: Expand

Add the new column without deleting the old column.

users
- id
- user_name
- full_name

Existing Version 1 continues working because user_name still exists.

Phase 2: Update application

Deploy Version 2 so it understands the new column.

During the transition, we may temporarily write to both columns.

For example:

- user_name = "Rahul Sharma"
- full_name = "Rahul Sharma"

This keeps both old and new application versions compatible.

Phase 3: Backfill existing data
Copy existing values from user_name to full_name for records that need migration.

Phase 4: Move all reads to full_name
After confirming that all application instances use the new column, stop depending on user_name.

Phase 5: Contract
Only after the old application version is no longer needed do we remove user_name.
This approach allows old and new application versions to coexist safely.

Important rule:
Do not make destructive database changes while old application instances may still depend on the previous schema.

7. Backward-Compatible API Changes
Zero-downtime deployment also requires API compatibility.
Suppose Version 1 returns:

{
"userId": 101,
"name": "Rahul"
}

Version 2 changes the response to:

{
"id": 101,
"fullName": "Rahul"
}

If the frontend still expects userId and name, it may break after deployment.

A safer approach is to introduce changes gradually.

For example:

1. Add the new response fields while keeping the old fields.
2. Update frontend consumers to use the new fields.
3. Confirm that old fields are no longer required.
4. Remove old fields in a later release.

The same principle applies to:
- API request fields.
- Database columns.
- Message queue event structures.
- Internal service communication.
- Shared libraries.

During rolling deployments, different application versions may communicate with one another. Therefore, API and event contracts should support version compatibility.

8. Background Jobs and Message Queues
Some applications process background jobs using Kafka, RabbitMQ, BullMQ, or other queue systems.
Deployment can interrupt background workers if they are terminated while processing jobs.

For example:

1. A worker receives a payment notification job.
2. It starts processing the job.
3. Deployment terminates the worker.
4. The job may be interrupted.

To handle this:

- Stop accepting new jobs before shutdown.
- Allow active jobs to complete when possible.
- Use graceful worker shutdown.
- Configure job locks and visibility timeouts appropriately.
- Retry jobs when processing fails.
- Make job handlers idempotent.
- Avoid processing the same business operation twice.

Idempotency is important because a job may be delivered again after a worker crashes.
For example, if a payment notification job is retried, it should not create duplicate payment records or charge the customer twice.

9. Monitoring and Automatic Rollback
A deployment should not be considered successful simply because the application starts.
We must monitor the new version after it begins receiving traffic.
Important metrics include:

- HTTP 5xx error rate.
- API response time.
- Request success rate.
- CPU and memory usage.
- Database connection failures.
- Queue processing failures.
- Kafka consumer lag.
- Payment and order success rates.

Suppose Version 1 has a 0.2% API error rate.
After deploying Version 2, the error rate increases to 8%.
This indicates that the new version may have a problem.
We should automatically stop the rollout and roll back traffic to the previous healthy version.
Rollback should be designed before deployment, not improvised after a production failure.
Also, rollback of application code does not automatically reverse database changes. This is another reason to use backward-compatible migrations.

10. How Kubernetes Helps Achieve Zero Downtime

Kubernetes supports rolling deployments through its Deployment resource.

For example:

apiVersion: apps/v1
kind: Deployment
metadata:
name: payment-service
spec:
replicas: 3

strategy:
type: RollingUpdate
rollingUpdate:
maxSurge: 1
maxUnavailable: 0

selector:
matchLabels:
app: payment-service

template:
metadata:
labels:
app: payment-service

    spec:
      containers:
        - name: payment-service
          image: payment-service:v2

          ports:
            - containerPort: 3000

          readinessProbe:
            httpGet:
              path: /ready
              port: 3000
            initialDelaySeconds: 5
            periodSeconds: 5

          livenessProbe:
            httpGet:
              path: /health
              port: 3000
            initialDelaySeconds: 10
            periodSeconds: 10

Explanation:

replicas: 3

Kubernetes maintains three application pods.

maxSurge: 1

Kubernetes can temporarily create one additional pod during deployment.

For example, instead of immediately removing an old pod, it can start a fourth pod running the new version.

maxUnavailable: 0

Kubernetes should not intentionally reduce the number of available replicas below the desired replica count during the rolling update.

readinessProbe

Kubernetes checks whether the application is ready to receive traffic.

If the readiness check fails, the pod is not considered ready for normal service traffic.

livenessProbe

Kubernetes checks whether the application is still functioning.

If the liveness check repeatedly fails, Kubernetes can restart the container.

Important:

Kubernetes rolling updates help reduce downtime, but they do not guarantee zero downtime by themselves.

We still need:
- Enough replicas and infrastructure capacity.
- Correct readiness and liveness probes.
- Graceful shutdown.
- Compatible database migrations.
- Proper load balancing.
- Application-level error handling.
- Monitoring and rollback.

11. What If All Instances Must Be Restarted?

Sometimes we cannot avoid restarting all instances, for example, when a configuration or infrastructure change requires it.
In that case, we can temporarily use another healthy environment or service capacity.

For example:

- Keep the existing production environment running.
- Start a replacement environment.
- Verify that the replacement is healthy.
- Move traffic to the replacement.
- Shut down the previous environment.

This is the basic idea behind blue-green deployment.

If the architecture does not have enough capacity to run old and new versions simultaneously, true zero downtime may not be achievable. We must plan additional capacity or accept a maintenance window.

12. Practical Example: Deploying a Payment Service

Suppose we have a payment service running on three instances.

All three instances run Version 1.

We want to deploy Version 2, which introduces a new payment validation feature.

A safe deployment process would be:

1. Build and test Version 2.
2. Deploy Version 2 to a new instance.
3. Check application readiness and database connectivity.
4. Add the new instance to the load balancer.
5. Send a small percentage of traffic to Version 2.
6. Monitor payment success rates, API errors, and response times.
7. Gradually increase traffic if the new version is healthy.
8. Stop sending new traffic to old instances.
9. Allow existing requests to finish through graceful shutdown.
10. Remove the old instances.
11. Confirm that all production traffic is handled by Version 2.

If Version 2 causes payment failures, we stop the rollout and route traffic back to Version 1.

We also ensure that database changes are backward-compatible so that Version 1 can continue working during rollback.

13. Which Deployment Strategy Should We Choose?

Rolling deployment:

- Replaces instances gradually.
- Uses fewer additional resources.
- Suitable for most ordinary application releases.
- Requires compatibility between old and new versions.

Blue-green deployment:

- Maintains two separate environments.
- Allows fast traffic switching.
- Provides a straightforward application rollback path.
- Requires additional infrastructure.

Canary deployment:

- Releases the new version to a small percentage of users.
- Helps identify production problems early.
- Useful for high-traffic or business-critical applications.
- Requires monitoring and controlled traffic routing.

The choice depends on the application's traffic, infrastructure, risk, and rollback requirements.

14. Important Interview Considerations

Zero downtime does not mean that deployment has no risk.

It means we design the deployment process so that users can continue using the service while the new version is introduced.

A complete zero-downtime strategy should consider:

- Multiple application instances.
- Load balancing.
- Health and readiness checks.
- Rolling, blue-green, or canary deployment.
- Graceful shutdown and connection draining.
- Backward-compatible database migrations.
- Backward-compatible APIs and events.
- Safe background worker shutdown.
- Monitoring and automatic rollback.
- Sufficient infrastructure capacity.

15. Interview Answer

To ensure zero downtime during deployment, I would run multiple application instances behind 
a load balancer and use a rolling deployment strategy.
Instead of stopping all existing instances, I would start a new instance with the
updated application version and wait until its readiness checks pass.
Once the new instance is healthy, I would add it to the load balancer, 
stop routing new requests to an old instance, and allow its existing
requests to finish through connection draining and graceful shutdown.
I would repeat this process until all instances run the new version.
I would also ensure backward-compatible database migrations and API 
changes because old and new application versions may run simultaneously during deployment.
For critical services, I could use blue-green deployment or canary deployment to 
reduce release risk and support fast rollback.
Finally, I would monitor error rates, response times, infrastructure health, and important business metrics. 
If the new version causes problems, 
I would stop the rollout and route traffic back to the previous healthy version.
The main principle is: never remove the existing healthy capacity until replacement 
capacity is ready to handle production traffic.