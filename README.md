# Quarkus 3.37.3: reflection-free Jackson NPE for a polymorphic `@JsonCreator` parameter

Minimal reproducer for a build-time (augmentation) `NullPointerException` in **Quarkus 3.37.3**
when the reflection-free Jackson deserializer is generated for a class whose `@JsonCreator`
parameter is a polymorphic (`@JsonTypeInfo`) type.

## Reproduce

```bash
mvn test
```

The build fails during augmentation — no test runs, because the application itself fails to build:

```
Build step io.quarkus.resteasy.reactive.jackson.deployment.processor.ResteasyReactiveJacksonProcessor#handleEndpointParams threw an exception: java.lang.NullPointerException
	at io.quarkus.gizmo.BytecodeCreatorImpl.newInstance(BytecodeCreatorImpl.java:187)
	at io.quarkus.gizmo.BytecodeCreator.newInstance(BytecodeCreator.java:196)
	at io.quarkus.resteasy.reactive.jackson.deployment.processor.JacksonDeserializerFactory.createDeserializedObject(JacksonDeserializerFactory.java:341)
	at io.quarkus.resteasy.reactive.jackson.deployment.processor.ResteasyReactiveJacksonProcessor.handleEndpointParams(ResteasyReactiveJacksonProcessor.java:444)
```

## The triggering shape

`Container` has **both** a no-arg constructor + setters **and** a `@JsonCreator` constructor whose
parameter is the polymorphic type `Animal` (`@JsonTypeInfo`). `ContainerResource` exposes it as a
`POST` body, which is enough for `handleEndpointParams` to generate its deserializer at build time.

Remove any one of these and the crash disappears:

- a plain (non-polymorphic) creator parameter type, or
- no no-arg constructor (only the `@JsonCreator`).

## Cause

`JacksonDeserializerFactory.createDeserializedObject` builds each constructor argument via
`readValueFromJson` and passes the results straight into `newInstance(...)`:

```java
params[i++] = readValueFromJson(..., fieldValue);   // returns null for a @JsonTypeInfo type
...
return deserData.methodCreator.newInstance(deserData.constructor, params);  // NPE: null element
```

`readValueFromJson` returns `null` for a type that `hasJsonTypeInfoInTypeChain` (it does not
generate a build-time deserializer for polymorphic types), and `createDeserializedObject` has no
guard for that `null`. The no-arg/setter path handles the same situation gracefully — it detects
the null handle and bails out to reflection-based Jackson (`deserializedHandle == null` →
`return false`), but the constructor path does not.

## Regression range

Introduced by the fix for
[#55410](https://github.com/quarkusio/quarkus/issues/55410)
([#55411](https://github.com/quarkusio/quarkus/pull/55411), first released in 3.37.3), which
started routing classes with a `@JsonCreator` through the constructor path.

| Quarkus | `mvn test` |
| --- | --- |
| 3.37.2 | builds; app starts (constructor path not taken for this shape) |
| 3.37.3 | augmentation `NullPointerException` (above) |

## Workaround

Disable the reflection-free optimization:

```properties
quarkus.rest.jackson.optimization.enable-reflection-free-serializers=false
```

## Environment

- Quarkus 3.37.3 (regression vs 3.37.2)
- `quarkus-rest`, `quarkus-rest-jackson`, JDK 17+
