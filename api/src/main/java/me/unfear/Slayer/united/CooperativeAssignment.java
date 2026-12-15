package me.unfear.Slayer.united;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Represents an immutable shared kill objective with a fixed membership snapshot. Reward
 * distribution is handled separately.
 *
 * @author creatorfromhell
 * @since 0.7.0
 */
public record CooperativeAssignment(
    UUID id, UUID party, Set<UUID> members, int task, int mob, int required, int kills) {

  public CooperativeAssignment {

    Objects.requireNonNull(id);
    Objects.requireNonNull(party);
    members = Set.copyOf(members);
    if (members.size() < 2 || required < 1 || kills < 0 || kills > required) {
      throw new IllegalArgumentException("Invalid assignment");
    }
  }

  /**
   * Calculates the shared kill requirement with a 65 percent increase per additional member.
   *
   * @param base personal kill requirement
   * @param members party size from two to five
   * @return rounded-up shared requirement
   * @throws IllegalArgumentException if the base or party size is invalid
   */
  public static int scaled(final int base, final int members) {

    if (base < 1 || members < 2 || members > 5) throw new IllegalArgumentException("Invalid size");
    return Math.toIntExact((base * (100L + 65L * (members - 1)) + 99) / 100);
  }

  /**
   * Credits one matching kill from an eligible member without exceeding the objective.
   *
   * @param member player credited with the kill
   * @param mobId killed monster type identifier
   * @return updated snapshot, or this snapshot if the kill is ineligible
   */
  public CooperativeAssignment credit(final UUID member, final int mobId) {

    if (!members.contains(member) || mob != mobId || kills == required) return this;
    return new CooperativeAssignment(id, party, members, task, mob, required, kills + 1);
  }
}
