# empik-marketplace-client

Empik Marketplace (Mirakl) Java client library.

## Logging

This library logs via Log4j2 under the `com.empik.marketplace` logger. Configure it in your application's `log4j2.xml`:

```xml
<Logger name="com.empik.marketplace" level="debug" additivity="false">
    <AppenderRef ref="Console"/>
</Logger>
```
