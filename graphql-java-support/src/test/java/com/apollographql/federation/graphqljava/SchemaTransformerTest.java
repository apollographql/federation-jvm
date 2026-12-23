package com.apollographql.federation.graphqljava;

import graphql.Scalars;
import graphql.schema.GraphQLAppliedDirective;
import graphql.schema.GraphQLAppliedDirectiveArgument;
import graphql.schema.GraphQLCodeRegistry;
import graphql.schema.GraphQLFieldDefinition;
import graphql.schema.GraphQLInterfaceType;
import graphql.schema.GraphQLNonNull;
import graphql.schema.GraphQLObjectType;
import graphql.schema.GraphQLSchema;
import java.util.Set;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class SchemaTransformerTest {

  private final GraphQLSchema TEST_SCHEMA =
      GraphQLSchema.newSchema()
          .query(
              GraphQLObjectType.newObject()
                  .name("Query")
                  .field(
                      GraphQLFieldDefinition.newFieldDefinition()
                          .name("helloWorld")
                          .type(Scalars.GraphQLString)
                          .build()))
          .build();

  private final GraphQLInterfaceType FOO_INTERFACE =
      GraphQLInterfaceType.newInterface()
          .name("FooInterface")
          .field(
              GraphQLFieldDefinition.newFieldDefinition()
                  .name("id")
                  .type(Scalars.GraphQLID)
                  .build())
          .withAppliedDirective(
              FederationDirectives.key
                  .toAppliedDirective()
                  .transform(
                      directive ->
                          directive.argument(
                              GraphQLAppliedDirectiveArgument.newArgument()
                                  .name("fields")
                                  .type(GraphQLNonNull.nonNull(_FieldSet.type))
                                  .valueProgrammatic("id")
                                  .build())))
          .build();

  private final GraphQLObjectType FOO_TYPE =
      GraphQLObjectType.newObject()
          .name("Foo")
          .field(
              GraphQLFieldDefinition.newFieldDefinition()
                  .name("id")
                  .type(Scalars.GraphQLID)
                  .build())
          .build();

  private final GraphQLAppliedDirective APPLIED_DIRECTIVE =
      FederationDirectives.key
          .toAppliedDirective()
          .transform(
              directive ->
                  directive.argument(
                      GraphQLAppliedDirectiveArgument.newArgument()
                          .name("fields")
                          .type(GraphQLNonNull.nonNull(_FieldSet.type))
                          .valueProgrammatic("id")
                          .build()));

  @Test
  public void getFederatedEntities_entityHasAppliedDirective_found() {
    final GraphQLSchema schema =
        TEST_SCHEMA.transform(
            schemaBuilder ->
                schemaBuilder.additionalType(
                    FOO_TYPE.transform(
                        objectBuilder -> objectBuilder.withAppliedDirective(APPLIED_DIRECTIVE))));

    final SchemaTransformer transformer = new SchemaTransformer(schema, false);
    Set<String> entities = transformer.getFederatedEntities();

    Assertions.assertFalse(entities.isEmpty());
    Assertions.assertEquals(1, entities.size());
    Assertions.assertTrue(entities.contains("Foo"));
  }

  @Test
  public void getFederatedEntities_interfaceEntityHasAppliedDirective_found() {
    final GraphQLSchema schema =
        TEST_SCHEMA.transform(
            schemaBuilder ->
                schemaBuilder
                    .codeRegistry(
                        GraphQLCodeRegistry.newCodeRegistry()
                            .typeResolver(FOO_INTERFACE, env -> FOO_TYPE)
                            .build())
                    .additionalType(
                        FOO_TYPE.transform(
                            objectBuilder ->
                                objectBuilder
                                    .withInterface(FOO_INTERFACE)
                                    .withAppliedDirective(APPLIED_DIRECTIVE))));

    final SchemaTransformer transformer = new SchemaTransformer(schema, false);
    Set<String> entities = transformer.getFederatedEntities();

    Assertions.assertFalse(entities.isEmpty());
    Assertions.assertEquals(1, entities.size());
    Assertions.assertTrue(entities.contains("Foo"));
  }

  @Test
  public void getFederatedEntities_entityHasDirective_found() {
    final GraphQLSchema schema =
        TEST_SCHEMA.transform(
            schemaBuilder ->
                schemaBuilder
                    .additionalDirective(FederationDirectives.key)
                    .additionalType(
                        FOO_TYPE.transform(
                            objectBuilder ->
                                objectBuilder.withDirective(FederationDirectives.key("id")))));

    final SchemaTransformer transformer = new SchemaTransformer(schema, false);
    Set<String> entities = transformer.getFederatedEntities();

    Assertions.assertFalse(entities.isEmpty());
    Assertions.assertEquals(1, entities.size());
    Assertions.assertTrue(entities.contains("Foo"));
  }

  @Test
  public void getFederatedEntities_interfaceEntityHasDirective_found() {
    final GraphQLSchema schema =
        TEST_SCHEMA.transform(
            schemaBuilder ->
                schemaBuilder
                    .codeRegistry(
                        GraphQLCodeRegistry.newCodeRegistry()
                            .typeResolver(FOO_INTERFACE, env -> FOO_TYPE)
                            .build())
                    .additionalDirective(FederationDirectives.key)
                    .additionalType(
                        FOO_TYPE.transform(
                            objectBuilder ->
                                objectBuilder
                                    .withInterface(FOO_INTERFACE)
                                    .withDirective(FederationDirectives.key("id")))));

    final SchemaTransformer transformer = new SchemaTransformer(schema, false);
    Set<String> entities = transformer.getFederatedEntities();

    Assertions.assertFalse(entities.isEmpty());
    Assertions.assertEquals(1, entities.size());
    Assertions.assertTrue(entities.contains("Foo"));
  }

  @Test
  public void getFederatedEntities_noEntities_notFound() {
    final GraphQLSchema schema =
        TEST_SCHEMA.transform(schemaBuilder -> schemaBuilder.additionalType(FOO_TYPE));

    final SchemaTransformer transformer = new SchemaTransformer(schema, false);
    Set<String> entities = transformer.getFederatedEntities();

    Assertions.assertTrue(entities.isEmpty());
  }
}
