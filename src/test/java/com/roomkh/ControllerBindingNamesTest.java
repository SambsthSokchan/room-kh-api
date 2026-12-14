package com.roomkh;

import com.roomkh.controller.RoomController;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.lang.reflect.Parameter;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertFalse;

class ControllerBindingNamesTest {

    @Test
    void roomBindingsDeclareNamesWithoutRelyingOnCompilerMetadata() {
        Arrays.stream(RoomController.class.getDeclaredMethods())
                .flatMap(method -> Arrays.stream(method.getParameters()))
                .forEach(this::assertBindingHasName);
    }

    private void assertBindingHasName(Parameter parameter) {
        RequestParam requestParam = parameter.getAnnotation(RequestParam.class);
        if (requestParam != null) {
            assertFalse(requestParam.name().isEmpty() && requestParam.value().isEmpty(), parameter.toString());
        }
        PathVariable pathVariable = parameter.getAnnotation(PathVariable.class);
        if (pathVariable != null) {
            assertFalse(pathVariable.name().isEmpty() && pathVariable.value().isEmpty(), parameter.toString());
        }
    }
}