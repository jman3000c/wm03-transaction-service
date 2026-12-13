/**
 * JPA entities mapped onto the ERD v1.3 tables in the {@code wm03_txn} database.
 *
 * <p>The SQL scripts in {@code src/main/resources/db/scripts} own the schema and Hibernate only
 * validates it ({@code ddl-auto: validate}, WA0101 Q-11). Reference tables are read only, so their
 * entities are marked {@code @Immutable}. Money is always {@link java.math.BigDecimal} (NFR-02).</p>
 */
package za.co.mindworx.wm03.domain;
