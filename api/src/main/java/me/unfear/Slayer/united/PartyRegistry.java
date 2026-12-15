package me.unfear.Slayer.united;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Maintains immutable party snapshots and enforces single-party membership. Registry operations are
 * confined to the server thread.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public final class PartyRegistry {

  private final Map<UUID, Party> parties = new LinkedHashMap<>();

  /**
   * Returns an immutable list of current party snapshots.
   *
   * @return current parties
   */
  public List<Party> all() {
    return List.copyOf(parties.values());
  }

  /**
   * Finds the party containing a member.
   *
   * @param member player identifier
   * @return matching party, or null
   */
  public Party of(final UUID member) {
    return parties.values().stream()
        .filter(p -> p.members().contains(member))
        .findFirst()
        .orElse(null);
  }

  /**
   * Validates and replaces the entire registry atomically in memory.
   *
   * @param next replacement snapshots
   * @throws IllegalArgumentException if party identifiers or memberships are duplicated
   */
  public void replace(final Collection<Party> next) {

    final Map<UUID, Party> checked = new LinkedHashMap<>();
    final Set<UUID> members = new HashSet<>();
    for (final Party p : next) {
      if (checked.putIfAbsent(p.id(), p) != null) {
        throw new IllegalArgumentException("Duplicate party");
      }
      for (final UUID m : p.members()) {
        if (!members.add(m)) throw new IllegalArgumentException("Duplicate member");
      }
    }
    parties.clear();
    parties.putAll(checked);
  }

  /**
   * Inserts or replaces a party while enforcing unique membership.
   *
   * @param p party snapshot
   */
  public void put(final Party p) {

    final List<Party> next = new ArrayList<>(all());
    next.removeIf(v -> v.id().equals(p.id()));
    next.add(p);
    /**
     * Validates and replaces the entire registry atomically in memory.
     *
     * @param next replacement snapshots
     * @throws IllegalArgumentException if party identifiers or memberships are duplicated
     */
    replace(next);
  }

  /**
   * Removes a party by identifier.
   *
   * @param id party identifier
   */
  public void remove(final UUID id) {
    parties.remove(id);
  }

  /**
   * Creates a private party with the member as leader.
   *
   * @param member initial member
   * @return created party
   * @throws IllegalArgumentException if the member already belongs to a party
   */
  public Party create(final UUID member) {

    if (of(member) != null) throw new IllegalArgumentException("Already in party");
    final Party p = new Party(UUID.randomUUID(), member, Set.of(member), false, Set.of());
    /**
     * Inserts or replaces a party while enforcing unique membership.
     *
     * @param p party snapshot
     */
    put(p);
    return p;
  }

  /**
   * Adds a member to a current party snapshot and clears readiness.
   *
   * @param p expected current snapshot
   * @param member joining player
   * @param limit maximum membership
   * @throws IllegalArgumentException if the snapshot is stale, the member already belongs to a
   *     party, or capacity is reached
   */
  public void join(final Party p, final UUID member, final int limit) {

    if (!p.equals(parties.get(p.id())) || of(member) != null || p.members().size() >= limit) {
      throw new IllegalArgumentException("Cannot join party");
    }
    final Set<UUID> members = new LinkedHashSet<>(p.members());
    members.add(member);
    /**
     * Inserts or replaces a party while enforcing unique membership.
     *
     * @param p party snapshot
     */
    put(new Party(p.id(), p.leader(), members, p.open(), Set.of()));
  }

  /**
   * Removes a member, transferring leadership or removing the empty party as necessary.
   *
   * @param member departing player
   * @throws IllegalArgumentException if the player has no party
   */
  public void leave(final UUID member) {

    final Party p = of(member);
    if (p == null) throw new IllegalArgumentException("No party");
    final Set<UUID> members = new LinkedHashSet<>(p.members());
    members.remove(member);
    if (members.isEmpty()) {
      /**
       * Removes a party by identifier.
       *
       * @param id party identifier
       */
      remove(p.id());
    } else {
      /**
       * Inserts or replaces a party while enforcing unique membership.
       *
       * @param p party snapshot
       */
      put(
          new Party(
              p.id(),
              p.leader().equals(member) ? members.iterator().next() : p.leader(),
              members,
              p.open(),
              Set.of()));
    }
  }

  /**
   * Represents an immutable membership, leadership, visibility, and readiness snapshot.
   *
   * @author creatorfromhell
   * @since 0.7.0
   */
  public record Party(UUID id, UUID leader, Set<UUID> members, boolean open, Set<UUID> ready) {

    public Party {

      Objects.requireNonNull(id);
      Objects.requireNonNull(leader);
      members = Collections.unmodifiableSet(new LinkedHashSet<>(members));
      ready = Set.copyOf(ready);
      if (!members.contains(leader) || !members.containsAll(ready)) {
        throw new IllegalArgumentException("Invalid party");
      }
    }
  }
}
