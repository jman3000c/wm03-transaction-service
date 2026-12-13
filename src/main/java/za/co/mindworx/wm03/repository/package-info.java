/**
 * Spring Data JPA repositories, one per entity that the service reads or writes.
 *
 * <p>Queries that load transactions for a response use entity graphs, so the type, channel,
 * location, status and risk level arrive in the same SELECT instead of one query per row.</p>
 */
package za.co.mindworx.wm03.repository;
