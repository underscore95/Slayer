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
 * Immutable party snapshots and single-membership registry. Main-thread confined.
 */
public final class PartyRegistry {

  private final Map<UUID, Party> parties = new LinkedHashMap<>();

  public List<Party> all() { return List.copyOf(parties.values()); }

  public Party of(UUID member) { return parties.values().stream().filter(p->p.members().contains(member)).findFirst().orElse(null); }

  public void replace(Collection<Party> next) {

    Map<UUID, Party> checked = new LinkedHashMap<>();
    Set<UUID> members = new HashSet<>();
    for(Party p : next) {
      if(checked.putIfAbsent(p.id(), p) != null) {
        throw new IllegalArgumentException("Duplicate party");
      }
      for(UUID m : p.members()) {
        if(!members.add(m)) throw new IllegalArgumentException("Duplicate member");
      }
    }
    parties.clear();
    parties.putAll(checked);
  }

  public void put(Party p) {
    List<Party> next = new ArrayList<>(all());
    next.removeIf(v->v.id().equals(p.id()));
    next.add(p);
    replace(next);
  }

  public void remove(UUID id) { parties.remove(id); }

  public Party create(UUID member) {

    if(of(member) != null) throw new IllegalArgumentException("Already in party");
    Party p = new Party(UUID.randomUUID(), member, Set.of(member), false, Set.of());
    put(p);
    return p;
  }

  public void join(Party p, UUID member, int limit) {

    if(!p.equals(parties.get(p.id())) || of(member) != null || p.members().size() >= limit) {
      throw new IllegalArgumentException("Cannot join party");
    }
    Set<UUID> members = new LinkedHashSet<>(p.members());
    members.add(member);
    put(new Party(p.id(), p.leader(), members, p.open(), Set.of()));
  }

  public void leave(UUID member) {

    Party p = of(member);
    if(p == null) throw new IllegalArgumentException("No party");
    Set<UUID> members = new LinkedHashSet<>(p.members());
    members.remove(member);
    if(members.isEmpty()) { remove(p.id()); } else {
      put(new Party(p.id(), p.leader().equals(member)? members.iterator().next() : p.leader(), members, p.open(), Set.of()));
    }
  }

  public record Party(UUID id, UUID leader, Set<UUID> members, boolean open, Set<UUID> ready) {

    public Party {

      Objects.requireNonNull(id);
      Objects.requireNonNull(leader);
      members = Collections.unmodifiableSet(new LinkedHashSet<>(members));
      ready = Set.copyOf(ready);
      if(!members.contains(leader) || !members.containsAll(ready)) {
        throw new IllegalArgumentException("Invalid party");
      }
    }
  }
}
