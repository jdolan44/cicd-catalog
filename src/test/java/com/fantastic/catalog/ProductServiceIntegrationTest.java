package com.fantastic.catalog;

import com.fantastic.catalog.entity.Product;
import com.fantastic.catalog.exception.ProductValidationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;

class ProductServiceIntegrationTest extends PostgresIntegrationTestBase {
    @Autowired private ProductService service;
    @Autowired private ProductRepository repository;

    private Long productId;

    @AfterEach
    void cleanUp() {
        if (productId != null) {
            repository.deleteById(productId);
        }
    }

    @ParameterizedTest(name = "{0}: accepted update is persisted")
    @CsvSource({
            "P1, false, 60.00, 10, Laptop",
            "P2, false, 50.00, 10, Laptop",
            "P4, false, 150.00, 10, Laptop",
            "D2, true, 100.00, 5, Laptop",
            "D5, true, 100.00, 10, Renamed laptop"
    })
    void acceptedUpdateIsPersisted(String scenario, boolean discontinued,
                                   String price, int stock, String name) {
        Product original = saveProduct(discontinued);
        Product update = product(discontinued, price, stock, name);

        Product result = service.updateProduct(original.getId(), update);

        assertProduct(result, original.getId(), update);
        assertProduct(repository.findById(original.getId()).orElseThrow(), original.getId(), update);
    }

    @ParameterizedTest(name = "{0}: rejected update leaves the product unchanged")
    @CsvSource({
            "P3, false, 49.99, 10, Product price cannot be decreased by more than 50% in one update",
            "D1, true, 100.00, 15, The stock quantity of a discontinued product cannot be increased",
            "D3, true, 120.00, 10, The price of a discontinued product cannot be modified",
            "D4, true, 90.00, 10, The price of a discontinued product cannot be modified"
    })
    void rejectedUpdateLeavesProductUnchanged(String scenario, boolean discontinued,
                                              String price, int stock, String error) {
        Product original = saveProduct(discontinued);
        Product update = product(discontinued, price, stock, original.getName());

        ProductValidationException exception = assertThrowsExactly(ProductValidationException.class,
                () -> service.updateProduct(original.getId(), update));

        assertThat(exception).hasMessage(error);
        assertProduct(repository.findById(original.getId()).orElseThrow(), original.getId(), original);
    }

    private Product saveProduct(boolean discontinued) {
        Product saved = repository.saveAndFlush(product(discontinued, "100.00", 10, "Laptop"));
        productId = saved.getId();
        return saved;
    }

    private static Product product(boolean discontinued, String price, int stock, String name) {
        Product product = new Product(name, "ELECTRONICS", "Description", new BigDecimal(price), stock);
        product.setDiscontinued(discontinued);
        return product;
    }

    private static void assertProduct(Product actual, Long id, Product expected) {
        assertThat(actual.getId()).isEqualTo(id);
        assertThat(actual.getUnitPrice()).isEqualByComparingTo(expected.getUnitPrice());
        assertThat(actual).usingRecursiveComparison().ignoringFields("id", "unitPrice").isEqualTo(expected);
    }
}
