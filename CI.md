# CI Notes

## Extra Part: Secrets
As asked, the repository has been configured to no longer contain secrets. [Here](https://gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog/-/commit/ff0b9401d2dc6b1921f8c25c6b57f73d417e8b88) is the exact commit in which all secrets were removed from the repository. All vital secrets still in the repository before this commit have been changed.
## Part 1: First Pipeline

To introduce a compiler error, I removed the opening brace used in the class declaration for `ProductController.java`. The below image shows the introduced bug on the left, as well as its corresponding fix on the right.

![an intentional bug which breaks compilation.](images/ci-intentional-bug.png)

The below links redirect to both the failing and passing pipelines:
- [The Failed Pipeline](https://gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog/-/pipelines/2972615928)
- [The Passing Pipeline](https://gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog/-/pipelines/2972632932)

The job log verifies that the missing open brace was the root of the build failure. This can be seen in line 980 of the failing build's job log, which reads: 

`
[ERROR] /builds/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog/src/main/java/com/fantastic/catalog/ProductController.java:[14,31] '{' expected
`.

Lines 981 through 1001 also show errors from java compilation, each of which reads `class, interface, enum, or record expected` for various lines in ProductController. These are a result of the missing open brace, causing java to read methods it detects as outside any class.

## Part 2: Stages, Unit Tests, Artifacts

To introduce a failed test case, I modified a business rule in `ProductService.java` which asserts that a product's quantity cannot be increased after it is discontinued. The below image shows where the bug was introduced (and subsequently fixed). 
![A bug which breaks two unit tests](images/unit-test-breaking-bug.png)

The relevant pipelines are listed below:
- [The Failed Pipeline](https://gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog/-/pipelines/2972977890)
- [The Passing Pipeline](https://gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog/-/pipelines/2972998701)
  
As a result of the bug, one test failed and one test threw an error. The job logs of [the failed unit test stage](https://gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog/-/jobs/17356720953) report which tests broke:

- `updateRejectsDiscontinuedStockIncrease()` 
- `updateAcceptsDiscontinuedStockAtOrBelowOriginal()`

The failure of these tests makes sense since they are related to the business rule which was intentionally broken.

***Why the build stage stayed green:*** The build stage only verifies if the code compiles, and does not run any unit tests. The introduced bug did not raise any compilation errors, causing the build stage to pass.

## Part 3: Cache, Reports, Coverage and Mutation Gates

To verify the time difference between pipelines with a warm cache and an empty cache, the following pipelines were tested:
- [Empty Cache](https://gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog/-/jobs/17452625349)
- [Warm Cache](https://gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog/-/pipelines/2987294715)

With caching, the build step shows to be approximately 13 seconds faster. The empty cache reports a total build duration of 42 seconds, as shown in [its build job](https://gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog/-/jobs/17452625349). Lines 38 and 39 provide a warning that the cache was not extracted. In contrast, The [job log of the warm cache pipeline](https://gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog/-/jobs/17452849065) reports a total build duration of 29 seconds. Lines 34 and 39 of the job log confirm that the cache was restored and successfully extracted.

### Coverage and Mutation Score of `ci-m3`
*the `ci-m3` tagged pipeline can be found [here](https://gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog/-/pipelines/2987309684/builds).*

Both the `unit-test` and `mutation-test` phase report 100% coverage in the pipeline. The coverage percentage sent from `mutation-test` indicates the mutation score, but both coverages can be found internally in its job log (see lines 872 and 874 for line coverage and mutation score, respectively). 

### Gate messages for Failed Pipeline

A failed pipeline can be found [here](https://gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog/-/pipelines/2987389952). This pipeline was created by commenting out a majority of the unit tests found in the ProductServiceTest class. As shown in the job list, the reported mutation score is 22% and the unit test coverage is approximately 19%. 
- The job log for mutation testing confirms the mutation score on line 424: `[ERROR] Failed to execute goal org.pitest:pitest-maven:1.25.1:mutationCoverage (default-cli) on project catalog: Mutation score of 22 is below threshold of 60 -> [Help 1]` 
- It also reports that line coverage for mutant classes was under its threshold on line 410: `>> Line Coverage (for mutated classes only): 18/80 (23%)`
- The job log for unit testing reports its failure on line 107: `[ERROR] Failed to execute goal org.jacoco:jacoco-maven-plugin:0.8.15:check (check-coverage) on project catalog: Coverage checks have not been met. See log for details. -> [Help 1]`

## Part 4: Integration Testing

The pipeline tagged `ci-m4`(found [here](https://gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog/-/pipelines/2990856674)) shows all three jobs in the test phase running in parallel. The successful pipeline also indicates that PostgreSQL has only been started once:
```
#Source: Lines 147-148 in integration-test job log

16:59:30.162 [main] INFO tc.postgres:15-alpine 
-- Container postgres:15-alpine started in PT3.299398706S
16:59:30.163 [main] INFO tc.postgres:15-alpine 
-- Container is started (JDBC URL: jdbc:postgresql://docker:32769/test?loggerLevel=OFF)
```

As expected, the integration tests took much longer than unit testing. Integration testing took approximately 1 minute and 17 seconds, while unit testing took 39 seconds. The time of each job is provided in the same pipeline cited above.

### The Failed Pipeline
The failed pipeline test can be found at the commit [here](https://gitlab.com/university-of-scranton/computing-sciences/courses/se-516/students/joseph-dolan/catalog/-/pipelines/2990833090). The below image confirms that both integration tests for scenario p3 have failed by commenting out the guardrail check in `ProductService`.
![A pipeline indicating that two tests from category p3 have failed](images/broken_p3_tests.png)

### Advantage of Integration Testing
One advantage of these integration tests is that they can verify whether the service accidentally updates data in Postgres. Unit tests easily verify that an invalid request is rejected, but integration testing also confirms the state of the database is consistent during a rejection. For example, the P3 scenario not only checks for rejection, but also verifies that the database still contains the original price value after rejection.

### Avoiding Coverage Failure on `integration-test`
coverage failure was avoided by using the flag `-Djacoco.skip=true`. This flag skips jaCoCo test coverage entirely, preventing the job from failure due to lack of coverage.

## Conclusion: Written Report
1. What is the difference between cache and artifacts? Name one thing in your pipeline that must be an artifact and one that should only be cached and explain why.
   - The cache is used to accelerate subsequent pipelines which use the same data. Artifacts are used to transfer data and reports between jobs in the pipeline, or to a human reading the pipeline report. One thing in the pipeline that must be an artifact are PITest's HTML reports, since they are meant to be viewed by a human and can be easily accessed after the pipeline has completed. One thing which should only be cached are maven build files, since they are isolated within the be build job, do not often change between pipelines, and are largely irrelevant to a person viewing the pipeline report. Cached maven build files are most useful for their acceleration of future pipelines, so they do not have to always be recreated from scratch.
2. Why does unit-test exclude integration tests? What would happen to your coverage and mutation numbers if it did not?
    - the `unit-test` job excludes integration tests in order to isolate each type of testing into its own job. This is useful since both jobs run in parallel, and the developer can more easily track which type of tests are failing. Including integration tests in unit testing and mutation testing may raise coverage and mutation scores, but it is disadvantageous because integration tests take considerably longer to run than unit tests and mutation tests. Unit tests and mutation tests should be able to cover the threshold on their own, whereas integration testing should only check if classes work well together in a larger environment.
3. PIT is the slowest job in your pipeline. Make the case for and against running it on every push, using your own job durations.
   - According to my own job durations, PITest actually had a shorter running time than integration tests. However, this could be a side effect of the small scale of the application. In the context of this project, I would keep running PITest every commit since the time difference between other testing jobs is negligible.
   - In the context of a larger application where PITest does take the longest, a strong case for running it each commit would be that mutation coverage more reliably assesses the strength of unit tests. As discussed in the previous assignment, unit tests can pass and have significant coverage without having any assertions at all. Having mutation testing each commit would verify that unit tests are strong enough.
   - The case against running mutation tests is that its runtime exceeds the usefulness of the tests. If unit tests are written correctly, running the entire suite for hundreds or thousands of mutants may impact the speed of integration and delivery.
4. Your integration tests need a privileged runner for Docker-in-Docker. What risk does that create on a shared runner, and what alternative from Module 4 would avoid it?
   - The privileged runner can create security risks through docker-in-docker through malformed CI code. With the inclusion of a shared runner, errors committed in one integration test could cause the other to fail. One way to avoid this would be to create a new test container for each integration test: It would prevent the issue of shared, privileged runners, but would damage performance significantly.
5. For the business rules, what does ProductServiceIntegrationTest prove that ProductControllerIntegrationTest does not, and the other way around? Would you keep both? Why?
   - The ProductServiceIntegrationTest specifically proves that methods from the ProductService have their intended effect on the database. In contrast, ProductControllerIntegrationTest verifies that HTTP requests are properly handled from the controller layer through the DB layer. I believe keeping both tests is worth it, since a variety of integration tests can more easily isolate where the problem is occurring. My only concern though is that ProductServiceIntegrationTest seems to test a subset of the classes being tested in ProductControllerIntegrationTest (service -> repository as opposed to controller -> service -> repository).
6. The specification does not say what happens when one request sets discontinued = true and also changes the price. State how your service handles it and point to the test that pins that behavior down.
   - My service handles this rule by checking the product which already exists in the database. Therefore, changing discontinued to true and changing the price at the same time is allowed. Prior to this question, no test was present to ensure this behavior. Two test cases were added, for both price and stock changes.

```java
@Test void updateAllowsPriceChangeIfUpdateDiscontinuesIt() {
        Product existing = product();
        existing.setDiscontinued(false);
        Product input = product();
        input.setUnitPrice(new BigDecimal("120.00"));
        input.setDiscontinued(true);
        when(repository.findById(1L)).thenReturn(Optional.of(existing));

        service.updateProduct(1L, input);

        assertAll(
                () -> assertEquals(0, new BigDecimal("120.00").compareTo(existing.getUnitPrice())),
                () -> assertEquals(true, existing.getDiscontinued()));
        verify(repository).save(existing);
    }

    @Test void updateAllowsStockIncreaseIfUpdateDiscontinuesIt() {
        Product existing = product();
        existing.setDiscontinued(false);
        Product input = product();
        input.setStockQuantity(15);
        input.setDiscontinued(true);
        when(repository.findById(1L)).thenReturn(Optional.of(existing));

        service.updateProduct(1L, input);

        assertAll(
                () -> assertEquals(15, existing.getStockQuantity()),
                () -> assertEquals(true, existing.getDiscontinued()));
        verify(repository).save(existing);
    }
```