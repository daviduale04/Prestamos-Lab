package ec.edu.upse.equipos.domain.model;

import java.util.function.Function;

public sealed interface Resultado<T, E> permits Resultado.Ok, Resultado.Err {

    record Ok<T, E>(T valor) implements Resultado<T, E> {}
    record Err<T, E>(E error) implements Resultado<T, E> {}

    static <T, E> Resultado<T, E> ok(T valor) {
        return new Ok<>(valor);
    }

    static <T, E> Resultado<T, E> err(E error) {
        return new Err<>(error);
    }

    default boolean esOk() {
        return this instanceof Ok<T, E>;
    }

    default <U> Resultado<U, E> map(Function<T, U> mapper) {
        return switch (this) {
            case Ok<T, E>(var v) -> new Ok<>(mapper.apply(v));
            case Err<T, E>(var e) -> new Err<>(e);
        };
    }

    default <U> Resultado<U, E> flatMap(Function<T, Resultado<U, E>> mapper) {
        return switch (this) {
            case Ok<T, E>(var v) -> mapper.apply(v);
            case Err<T, E>(var e) -> new Err<>(e);
        };
    }
}
