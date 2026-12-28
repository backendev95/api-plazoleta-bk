package co.com.bancolombia.model.enums;

import lombok.Getter;

@Getter
public enum ExceptionCodeEnum {

    RESTAURANT_NOT_FOUND("Restaurante no encontrado."),
    RESTAURANT_NAME_MUST_CONTAIN_LETTERS(
            "El nombre del restaurante no puede ser solo numérico, puede tener letras y números."),
    NIT_MUST_BE_NUMERIC_AND_MAX_10_DIGITS("El NIT debe ser numérico, de máximo 10 dígitos."),
    RESTAURANT_PHONE_MUST_HAVE_MAX_13_CHARACTERS(
            "El celular debe tener máximo 13 caracteres y puede iniciar con +."),
    USER_MUST_HAVE_OWNER_ROLE("El usuario indicado no tiene el rol PROPIETARIO."),
    USER_MUST_HAVE_EMPLOYEE_ROLE("El usuario indicado no tiene el rol EMPLEADO."),
    NIT_ALREADY_REGISTERED("El NIT ya se encuentra registrado."),
    USER_MUST_HAVE_CLIENT_ROLE("El usuario indicado no tiene el rol CLIENTE."),
    EMPLOYEE_NOT_ASSIGNED_TO_RESTAURANT("El empleado no pertenece a un restaurante."),

    DISH_USER_NOT_AUTHORIZED_OR_NOT_OWNER("El restaurante es de otro propietario o el rol no es PROPIETARIO."),
    DISH_CATEGORY_NOT_FOUND("Categoría no encontrada."),
    DISH_NOT_FOUND("Plato no encontrado."),

    AUTH_TOKEN_MISSING_INVALID_OR_EXPIRED("Token ausente, inválido o expirado."),
    AUTH_USER_NOT_AUTHORIZED("No tiene permisos para realizar esta acción."),

    GENERAL_FIELD_REQUIRED("El campo es obligatorio."),
    GENERAL_FIELD_EXCEEDS_MAX_LENGTH("El campo supera la longitud máxima permitida."),
    GENERAL_VALUE_MUST_BE_GREATER_THAN_ZERO("El valor debe ser mayor a cero."),
    GENERAL_INVALID_REQUEST("La petición no es válida."),
    GENERAL_UNEXPECTED_ERROR("Ocurrió un error inesperado."),
    GENERAL_REQUIRED_PARAMETER("El parámetro '%s' es obligatorio."),
    GENERAL_RECORDS_NOT_FOUND("No se encontraron registros."),
    GENERAL_INVALID_FIELD_VALUE("El '%s' es inválido."),
    GENERAL_PARAMETER_OUT_OF_RANGE("El '%s' está fuera de rango."),

    ORDER_MUST_HAVE_AT_LEAST_ONE_DISH("El pedido debe tener al menos un plato."),
    ORDER_DISH_QUANTITY_MUST_BE_GREATER_THAN_ZERO("La cantidad de cada plato debe ser mayor a cero."),
    ORDER_ALREADY_IN_PROGRESS("Ya tiene un pedido en proceso."),
    ORDER_ONE_OR_MORE_DISHES_NOT_FOUND("Uno o más platos no existen."),
    ORDER_DISHES_MUST_BELONG_TO_SELECTED_RESTAURANT("Todos los platos deben pertenecer al restaurante seleccionado."),
    ORDER_ONE_OR_MORE_DISHES_UNAVAILABLE("Uno o más platos no están disponibles."),
    ORDER_NOT_FOUND("Pedido no encontrado."),
    ORDER_AND_EMPLOYEE_DIFFERENT_RESTAURANT("La orden y el empleado no pertenecen al mismo restaurante."),
    ORDER_ALREADY_ASSIGNED_TO_OTHER_EMPLOYEE("El pedido ya esta asignado a otro empleado."),
    ORDER_ALREADY_ASSIGNED_TO_EMPLOYEE("Ya tienes asignada esta orden."),
    ORDER_NOT_BELONG_TO_CLIENT("Lo sentimos, el pedido le pertenece a otro cliente"),
    ORDER_STATUS_NOT_PENDING("Lo sentimos, tu pedido ya está '%s' y no puede cancelarse."),
    ORDER_STATUS_CANCELLED("Su pedido ya había sido '%s'."),
    ORDER_STATUS_NOT_PREPARING("El pedido no esta en PREPARACIÓN, estado actual '%s'."),
    ORDER_STATUS_NOT_READY("El pedido no esta en LISTO, estado actual '%s'."),
    ORDER_INCORRECT_PIN_INSERTED("El PIN ingresado es incorrecto."),

    USER_SERVICE_ERROR("Ocurrió un error con el servicio de usuarios."),
    ORDER_TRACE_SERVICE_ERROR("Ocurrió un error con el servicio de trazabilidad."),
    USER_ID_REQUIRED("El id del usuario es obligatorio."),
    USER_NOT_FOUND("Usuario no encontrado.");


    private final String code;
    private final String description;


    ExceptionCodeEnum(String description) {
        this.code = this.name();
        this.description = description;
    }

    public String formatMessage(Object... args) {
        return args == null || args.length == 0
                ? description
                : String.format(description, args);
    }

}
