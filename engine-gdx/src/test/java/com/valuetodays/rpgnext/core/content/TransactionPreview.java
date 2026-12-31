package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.event.EventDefinition.MoneyChange;
import com.valuetodays.rpgnext.core.event.EventDefinition.ResourceTransaction;
import java.util.Optional;

/** Test-classpath bridge to the same pure preparation used by GameSession. No publication or feedback. */
public final class TransactionPreview {
    private TransactionPreview() {}

    public record Failure(String reason, int operation) {}

    public static Optional<Failure> rejection(GameSession game, ResourceTransaction transaction) {
        var input = new ResourceTransactionPreparation.State(game.silver(), game.bag(), game.characters(),
            game.conditionResources().activeParty());
        var spec = transaction.spec();
        var result = ResourceTransactionPreparation.prepare(spec, input, game.content().inventory(), game.content().battle());
        if (result instanceof ResourceTransactionPreparation.Rejected rejected) {
            return Optional.of(new Failure(rejected.reason().name(), spec.operations().indexOf(rejected.operation()) + 1));
        }
        var prepared = (ResourceTransactionPreparation.Prepared) result;
        if (prepared.silver() > GameSession.SILVER_LIMIT) {
            for (int i = 0; i < spec.operations().size(); i++) {
                if (spec.operations().get(i) instanceof MoneyChange money && money.gain()) {
                    return Optional.of(new Failure("MONEY_OVERFLOW", i + 1));
                }
            }
            throw new IllegalStateException("Silver overflow without a credit");
        }
        return Optional.empty();
    }
}
