package com.javafest.ecommerce.workshop;

@FunctionalInterface
public interface LoadTask {
    int execute(int index) throws Exception;
}
