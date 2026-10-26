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