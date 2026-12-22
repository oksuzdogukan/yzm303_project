# Design patterns in LocalReady

This section of the design document explains the three GoF patterns the project uses: **Factory Method**, **Singleton** and **Abstract Factory**. Each one solves a real problem of LocalReady, and each has an owner who wrote it and a second person who reviewed it and can defend it.

| Pattern | Problem it solves in LocalReady | Where (package) | Written by | Reviewed by | SOLID |
|---|---|---|---|---|---|
| Factory Method | Build the right evaluator, with checked parameters, from a criterion stored as rule type + JSON | `evaluation.creator`, `evaluation.evaluator` | Ali | Yaman | OCP, SRP, DIP, LSP |
| Singleton | One immutable list of the supported rule types and their Creators, shared by the criteria module and the rule engine | `evaluation.RuleCatalog` | Yaman | Ali | SRP |
| Abstract Factory | Each notification channel needs a formatter and a sender that belong together (HTML e-mail + SMTP, short text + database) | `notification.channel`, `notification.email`, `notification.inapp` | Tunahan | Berivan | OCP, DIP |

**Why only creational patterns?** The hard part of this project is turning data into the right object: a criterion row into an evaluator, a channel into a formatter and sender pair. That is an object creation problem, and creational patterns exist for it. Behaviour that may change, such as the decision rule, is kept open with interfaces and polymorphism (OCP, DIP); see [section 5](#5-related-design-decisions).

Each pattern below follows the same eight steps: problem, code without the pattern, why this pattern, GoF roles, UML and code, SOLID, tests, cost.

---

## 1. Factory Method

### 1.1 Problem

A buyer defines criteria as data, not code (guide §3.1). Each criterion is stored as a rule type and JSON parameters:

```json
{ "name": "OHS certificate", "ruleType": "DOCUMENT_VALID", "mandatory": true, "weight": 3,
  "params": { "documentTypes": ["ISO_45001", "OHSAS_18001"], "minRemainingDays": 0 } }
```

To evaluate an application, the system needs, for every criterion, an evaluator object of the right class, with its parameters read and checked. Each rule type has different parameters: `DOCUMENT_VALID` needs a list of document types and a day count, `MIN_EXPERIENCE_YEARS` needs a number of years, `MANUAL_CHECK` needs guidance text for the reviewer. The same parameter rules must also be applied when the buyer saves a criterion, so that broken parameters never reach the database.

### 1.2 Without the pattern

```java
// Every new rule type changes this method (OCP violation).
// Reading JSON and creating objects for all types pile up in one place (SRP violation).
switch (requirement.ruleType()) {
    case DOCUMENT_VALID -> evaluator = new DocumentValidEvaluator(
            json.getList("documentTypes"), json.getInt("minRemainingDays"));
    case MIN_EXPERIENCE_YEARS -> evaluator = new MinExperienceEvaluator(json.getInt("years"));
    case MANUAL_CHECK -> evaluator = new ManualCheckEvaluator(json.getString("guidance"));
}
```

The criteria module would need a second `switch` to validate parameters on save, and the two would drift apart.

### 1.3 Why Factory Method

- **Alternative 1, the `switch` above** (or the same `switch` moved into an `EvaluatorFactory.create(type)` method). Moving it is a *Simple Factory*: not a GoF pattern, and it still changes for every new rule type.
- **Alternative 2, evaluators that read their own JSON.** Each evaluator would parse and validate in its constructor, but someone still has to decide which class to create, and validation on save would need throwaway evaluator objects.
- **Factory Method:** the abstract `RuleEvaluatorCreator` knows the steps of a check (build the evaluator, run it) but not which class to build. That decision is a `protected abstract` method, `createEvaluator(params)`, that each subclass overrides. The parameter rules of a type live in exactly one place, its Creator, and serve both evaluation (`check`) and validation on save (`validate`).

### 1.4 GoF roles

| GoF role | Class |
|---|---|
| Creator | `RuleEvaluatorCreator` (abstract) |
| ConcreteCreator | `DocumentValidCreator`, `MinExperienceCreator`, `ManualCheckCreator` |
| Product | `RequirementEvaluator` (interface) |
| ConcreteProduct | `DocumentValidEvaluator`, `MinExperienceEvaluator`, `ManualCheckEvaluator` |
| Factory method | `RuleEvaluatorCreator.createEvaluator(RuleParams)` |
| Operation that uses it | `RuleEvaluatorCreator.check(RequirementSpec, EvaluationContext)` and `validate(RuleParams)` |

### 1.5 UML and code

Full diagram: [`uml/rule-engine.puml`](uml/rule-engine.puml) (PlantUML, together with the Singleton).

```mermaid
classDiagram
    class RuleEvaluatorCreator {
        <<abstract>>
        +type() RuleType*
        +check(spec, ctx) RequirementResult
        +validate(params) void
        #createEvaluator(params) RequirementEvaluator*
    }
    class RequirementEvaluator {
        <<interface>>
        +evaluate(ctx) RequirementResult
    }
    RuleEvaluatorCreator <|-- DocumentValidCreator
    RuleEvaluatorCreator <|-- MinExperienceCreator
    RuleEvaluatorCreator <|-- ManualCheckCreator
    RequirementEvaluator <|.. DocumentValidEvaluator
    RequirementEvaluator <|.. MinExperienceEvaluator
    RequirementEvaluator <|.. ManualCheckEvaluator
    RuleEvaluatorCreator ..> RequirementEvaluator : uses
    DocumentValidCreator ..> DocumentValidEvaluator : «create»
    MinExperienceCreator ..> MinExperienceEvaluator : «create»
    ManualCheckCreator ..> ManualCheckEvaluator : «create»
```

Two parallel hierarchies: each ConcreteCreator creates its own ConcreteProduct; the Creator knows only the Product interface.

The Creator (`evaluation/creator/RuleEvaluatorCreator.java`):

```java
public abstract class RuleEvaluatorCreator {

    public abstract RuleType type();

    /** Factory method: reads and validates this rule type's parameters and builds the evaluator. */
    protected abstract RequirementEvaluator createEvaluator(RuleParams params);

    public final RequirementResult check(RequirementSpec requirement, EvaluationContext ctx) {
        if (requirement.ruleType() != type()) {
            throw new IllegalArgumentException(getClass().getSimpleName() + " handles " + type()
                    + ", not " + requirement.ruleType());
        }
        RequirementEvaluator evaluator = createEvaluator(requirement.params()); // the subclass picks the class
        return evaluator.evaluate(ctx);
    }

    /** The criteria module calls this before saving, so parameter rules live in one place. */
    public final void validate(RuleParams params) {
        createEvaluator(params);
    }
}
```

A ConcreteCreator (`DocumentValidCreator`):

```java
@Override
protected RequirementEvaluator createEvaluator(RuleParams params) {
    return new DocumentValidEvaluator(
            params.requireStringList("documentTypes"),        // missing or wrong type: InvalidRuleParamsException
            params.requireNonNegativeInt("minRemainingDays"));
}
```

Design details worth knowing:
- `check` and `validate` are `final`: subclasses decide *what* to create, never *how* a check runs.
- `createEvaluator` is `protected`: callers cannot skip `check` and build evaluators themselves.
- Evaluators never touch the database. They get everything from `EvaluationContext` (documents, experience years, and "today" from a `Clock`), so they are pure functions of their input.
- Every evaluator returns a `RequirementResult(status, reason, requiredAction)`. The record refuses a blank reason, so "every decision has a reason" (FR-10) is enforced by the type, not by discipline.
- Broken parameters throw `InvalidRuleParamsException`, which extends `IllegalArgumentException`; the shared error handler answers 400 (#17).

### 1.6 SOLID

- **OCP:** a new rule type, for example `MIN_EMPLOYEES`, is a new `MinEmployeesCreator`, a new `MinEmployeesEvaluator` and one line in `RuleCatalog`. No existing Creator or Evaluator changes.
- **SRP:** each Creator reads and checks only its own type's parameters; each Evaluator performs only its own check.
- **DIP:** the assessment module depends on the `RequirementChecker` port, and through it on the `RuleEvaluatorCreator` and `RequirementEvaluator` abstractions, never on a concrete evaluator.
- **LSP:** all evaluators keep the same contract. Missing data is a `MISSING` result with a reason and a required action, never an exception, so the calling loop works the same for any evaluator.

### 1.7 Tests

| Test | What it shows |
|---|---|
| `ConcreteCreatorsTest` (TC-05, TC-06) | Each Creator reports its type and builds its own Evaluator class; each rejects bad parameters (missing, empty list, negative days, blank guidance) |
| `RuleEvaluatorCreatorTest` | `check` runs end to end with the guide's §3.1 parameters; a Creator refuses a criterion of another type; `validate` accepts good and rejects bad parameters |
| `EvaluatorContractTest` | LSP as a test: every evaluator, with full, empty and partial data, returns a result with a reason and never throws |
| `DocumentValidEvaluatorTest` (TC-01…TC-04), `MinExperienceEvaluatorTest`, `ManualCheckEvaluatorTest` | Each evaluator alone, with a hand-built context and a fixed clock; boundary days (30 days left is enough, 29 is not) |
| `GuideScenarioGoldenTest` (#28) | The guide's worked example (§3.1 criteria, §3.2 supplier, today fixed at 12/12/2026) runs through the real catalog, Creators, evaluators and decision policy, and produces the §3.2 decision table row by row |

The pattern makes testing easy because each evaluator is a small object with no dependencies: it is created with `new` and given a context; no Spring, no database, no mocks.

### 1.8 Cost

Two parallel hierarchies mean two classes per rule type (six classes for three types, plus the abstract Creator and the interface). We accept this because the classes are small (20–90 lines), independent of each other, and each can be read and tested alone. The alternative, one growing `switch`, is shorter today but changes with every new rule type.

---

## 2. Singleton

### 2.1 Problem

"Which rule types does the system support, and which Creator handles each?" is needed in more than one place:

1. **On save:** the criteria module must reject an unknown rule type and validate the parameters with the right Creator (`CriteriaRuleValidatorImpl`).
2. **On evaluation:** the rule engine must find the Creator of each criterion (`RequirementCheckerImpl`).
3. **On the criteria screen:** the buyer should choose only from supported rule types (`supportedTypes()`).

If each place kept its own list, one could be updated and the other forgotten, and a buyer could save a criterion that nothing can evaluate. There must be exactly one list.

### 2.2 Without the pattern

```java
// In the criteria module
private static final Set<RuleType> ALLOWED = Set.of(DOCUMENT_VALID, MIN_EXPERIENCE_YEARS);   // forgot MANUAL_CHECK

// In the rule engine
Map<RuleType, RuleEvaluatorCreator> creators = new HashMap<>();   // a second copy, mutable
creators.put(DOCUMENT_VALID, new DocumentValidCreator());
...
```

Two sources of truth, and the second one can be changed at run time by anyone who holds a reference.

### 2.3 Why Singleton

- **A Spring bean** would also give one instance, but the `evaluation` package must not depend on Spring (it depends only on the JDK and `shared`), and a bean does not stop anyone from calling `new`.
- **Static methods on a utility class** would work, but they cannot be passed as an object and hide the "one catalog" idea.
- **Singleton:** the class itself guarantees one instance, and that instance is immutable. The catalog has no dependencies (no database, no network), so the usual Singleton problems (hidden dependencies, hard to replace in tests) do not apply; see 2.8.

### 2.4 GoF roles

| GoF role | Class / member |
|---|---|
| Singleton | `RuleCatalog` |
| Unique instance | `private static final RuleCatalog INSTANCE` |
| Access point | `public static RuleCatalog getInstance()` |

### 2.5 UML and code

```mermaid
classDiagram
    class RuleCatalog {
        <<Singleton>>
        -RuleCatalog INSTANCE$
        -Map creators
        -RuleCatalog()
        +getInstance()$ RuleCatalog
        +creatorFor(type) RuleEvaluatorCreator
        +supportedTypes() Set
    }
    RuleCatalog --> RuleCatalog : INSTANCE
    RuleCatalog --> "3" RuleEvaluatorCreator : immutable map
```

(`$` marks static members; in UML they are underlined.)

`evaluation/RuleCatalog.java`:

```java
public final class RuleCatalog {                                   // final: no subclass can break the rule
    private static final RuleCatalog INSTANCE = new RuleCatalog(); // created once, when the class loads
    private final Map<RuleType, RuleEvaluatorCreator> creators;

    private RuleCatalog() {                                        // no `new RuleCatalog()` from outside
        creators = Map.of(                                         // immutable map
            RuleType.DOCUMENT_VALID, new DocumentValidCreator(),
            RuleType.MIN_EXPERIENCE_YEARS, new MinExperienceCreator(),
            RuleType.MANUAL_CHECK, new ManualCheckCreator());
    }

    public static RuleCatalog getInstance() { return INSTANCE; }

    public RuleEvaluatorCreator creatorFor(RuleType type) {
        if (type == null || !creators.containsKey(type))
            throw new UnknownRuleTypeException(type);
        return creators.get(type);
    }

    public Set<RuleType> supportedTypes() { return creators.keySet(); }
}
```

Used in two Spring components of the criteria module, which keeps the Singleton call at the edge:

```java
// RequirementCheckerImpl: the real implementation of the assessment's RequirementChecker port
return RuleCatalog.getInstance().creatorFor(spec.ruleType()).check(spec, context);

// CriteriaRuleValidatorImpl: called when a buyer saves or publishes a criterion
RuleCatalog.getInstance().creatorFor(type).validate(params);
```

### 2.6 Ways to implement a Singleton, and our choice

| Variant | Behaviour | In this project |
|---|---|---|
| **Eager initialization** | `static final` field, created when the class loads; the JVM makes this thread-safe | **Chosen:** the catalog is small and always needed |
| Lazy + `synchronized` | Created on first call; every `getInstance()` takes a lock | Unnecessary cost |
| Double-checked locking | Lazy and fast, but the field must be `volatile`; easy to get wrong | Not needed |
| Holder idiom (static nested class) | Lazy and thread-safe without locks | A valid alternative |
| `enum` Singleton | Also safe against serialization and reflection (Effective Java) | A valid alternative |

### 2.7 SOLID

- **SRP:** the class has one job, to be the catalog. It does not evaluate anything; the Creators do.
- **OCP:** adding a rule type adds one line to the map. Evaluation logic is not touched. (Automatic discovery, for example with `ServiceLoader`, could remove even that line; we chose the explicit list because it is easy to read and to defend.)
- **DIP tension, contained:** a `getInstance()` call is a hidden dependency. We keep it in two small adapter classes of the criteria module; the assessment module only knows the `RequirementChecker` interface.

### 2.8 Tests

| Test | What it shows |
|---|---|
| `RuleCatalogTest.singletonIdentity` | `getInstance()` always returns the same object |
| `RuleCatalogTest.registersAllAgreedTypes` | All three rule types are registered, each maps to the Creator of that type, and the same Creator is returned every time |
| `RuleCatalogTest.registryIsImmutable` | The list of types cannot be changed from outside |
| `RuleCatalogTest.rejectsNullType` | An unknown or `null` type throws `UnknownRuleTypeException` |
| `GuideScenarioGoldenTest` (#28) | The real catalog is used in the full guide scenario |

The catalog is easy to test even though it is a Singleton, because it is immutable and its Creators are plain objects without dependencies: the real catalog behaves the same in every test, so there is nothing to replace.

### 2.9 Cost and risks

| Known Singleton risk | How this design limits it |
|---|---|
| Global mutable state | The catalog is immutable: `final` fields, `Map.of`, no setters |
| Hard to replace in tests | Its Creators need no database or network, so tests use the real catalog |
| Hidden dependency (tension with DIP) | Only the dependency-free catalog is a Singleton. Services that use the database, e-mail or files are Spring beans injected through constructors |
| A new rule type changes the constructor | One line; no evaluation logic changes |

**GoF Singleton is not Spring's singleton scope.** Spring creates one instance of each bean by default, but the class itself does not prevent a second `new`. In a GoF Singleton the class guarantees it (private constructor). We use Spring's scope for services with dependencies, and the GoF Singleton only for the immutable, dependency-free catalog.

---

## 3. Abstract Factory

> Code: PR #24 (Tunahan), merged into `main`.

### 3.1 Problem

The system must notify people (FR-11): when a decision is made, when changes are requested, when a document is about to expire. There are two channels, and each needs two parts that **must match**:

- **E-mail:** an HTML message with a subject, sent over SMTP.
- **In-app:** a short plain text, at most 500 characters, saved in the notification table.

An HTML body saved into the in-app table, or a 500-character text sent as an e-mail, would be a bug.

### 3.2 Without the pattern

```java
if (channel == EMAIL) {
    String html = "<h2>" + subject + "</h2>...";
    mailSender.send(...);
} else if (channel == IN_APP) {
    String text = shorten(body);
    repository.save(new Notification(userId, text));
}
// A new channel (SMS) changes this service; nothing stops mixing an HTML formatter with the in-app sender.
```

### 3.3 Why Abstract Factory

- **Factory Method** creates *one* product per subclass. Here we need *two* products that belong together, chosen as a pair.
- **Separate injection** of a formatter and a sender would allow any combination, including wrong ones.
- **Abstract Factory:** each channel becomes a factory that creates its own family (formatter + sender). The client takes both products from the same factory, so a mismatched pair cannot be built.

### 3.4 GoF roles

| GoF role | Class |
|---|---|
| AbstractFactory | `NotificationFactory` |
| ConcreteFactory | `EmailNotificationFactory`, `InAppNotificationFactory` |
| AbstractProduct | `MessageFormatter`, `MessageSender` |
| ConcreteProduct | `HtmlEmailFormatter`, `SmtpMessageSender` (e-mail family); `ShortTextFormatter`, `DatabaseMessageSender` (in-app family) |
| Client | `NotificationService` |

### 3.5 UML and code

Full diagram: [`uml/notification-system.puml`](uml/notification-system.puml).

```mermaid
classDiagram
    class NotificationFactory {
        <<interface>>
        +createFormatter() MessageFormatter
        +createSender() MessageSender
    }
    class MessageFormatter {
        <<interface>>
        +format(notice) Message
    }
    class MessageSender {
        <<interface>>
        +send(recipient, message) void
    }
    NotificationService --> NotificationFactory : uses
    NotificationFactory <|.. EmailNotificationFactory
    NotificationFactory <|.. InAppNotificationFactory
    MessageFormatter <|.. HtmlEmailFormatter
    MessageFormatter <|.. ShortTextFormatter
    MessageSender <|.. SmtpMessageSender
    MessageSender <|.. DatabaseMessageSender
    EmailNotificationFactory ..> HtmlEmailFormatter : «create»
    EmailNotificationFactory ..> SmtpMessageSender : «create»
    InAppNotificationFactory ..> ShortTextFormatter : «create»
    InAppNotificationFactory ..> DatabaseMessageSender : «create»
```

```java
public interface NotificationFactory {                         // AbstractFactory
    MessageFormatter createFormatter();
    MessageSender createSender();
}

public class EmailNotificationFactory implements NotificationFactory {   // ConcreteFactory: e-mail family
    public MessageFormatter createFormatter() { return new HtmlEmailFormatter(); }
    public MessageSender createSender()       { return new SmtpMessageSender(mailSender, from); }
}

// Client (NotificationService): both products always come from the same factory
Message message = factory.createFormatter().format(notice);
factory.createSender().send(user, message);
```

`NotificationService` receives every `NotificationFactory` bean as a `List` and sends through each channel. It never throws: a failing channel is logged and does not stop the others, because notifications run inside the reviewer's transaction and must not roll back a decision.

### 3.6 SOLID

- **OCP:** a new channel, for example SMS, is an `SmsNotificationFactory` and two product classes. `NotificationService` does not change.
- **DIP:** the client knows only the interfaces, not `SmtpMessageSender` or `JavaMailSender`.
- **SRP:** formatting and sending are separate classes; the service only coordinates.

### 3.7 Tests

| Test | What it shows |
|---|---|
| `EmailNotificationFactoryTest` (TC-10) | The e-mail factory builds a matching family: the HTML formatter and the SMTP sender; user input is escaped in the HTML |
| `InAppNotificationFactoryTest` | The in-app factory builds the short-text formatter and the database sender; long text is cut to 500 characters |
| `NotificationServiceTest` (TC-11) | The service sends through the factory it is given (a fake one in the test); one failing channel or recipient does not stop the others |
| `NotificationFlowTest` | End to end with a real mail server (Mailpit): the supplier gets an e-mail and an in-app notification; nothing is sent if the assessment change is rolled back |

### 3.8 Cost

Adding a new channel is easy, but adding a new *kind of product* to every family, for example `createAttachmentBuilder()`, changes the interface and every concrete factory. New families are cheap; new product types are expensive. We expect new channels, not new product types, so the trade-off fits.

---

## 4. Comparisons asked in the oral exam

### 4.1 Simple Factory is not Factory Method

Moving the `switch` of 1.2 into `EvaluatorFactory.create(type)` is a Simple Factory: one class decides with a conditional and still changes for every new type. In Factory Method, the decision is made by **inheritance**: the superclass declares an abstract creation method and each subclass overrides it.

### 4.2 Factory Method vs Abstract Factory

| | Factory Method (rule engine) | Abstract Factory (notifications) |
|---|---|---|
| Creates | One product (`RequirementEvaluator`) | A family of matching products (formatter + sender) |
| Mechanism | Inheritance: a subclass overrides the factory method | Composition: the client is given a factory object |
| Who uses the product | The Creator itself, in its own operation (`check`) | A separate client (`NotificationService`) |
| In LocalReady | Rule type → evaluator | Channel → formatter + sender |

Each `createX()` method of an Abstract Factory is itself a small factory method; the GoF book notes that Abstract Factory is often implemented with factory methods.

### 4.3 How the three work together

One reviewer action uses all three patterns:

1. `POST /api/assessments/{id}/evaluate`: for each criterion, `RuleCatalog.getInstance()` (**Singleton**) gives the Creator, whose `createEvaluator` (**Factory Method**) builds the evaluator that produces the result and its reason.
2. `POST /api/assessments/{id}/decide`: the `DecisionPolicy` turns the results into QUALIFIED or NOT QUALIFIED.
3. The decision is announced through each `NotificationFactory` (**Abstract Factory**): an HTML e-mail and an in-app message.

The sequence diagram is in [`../uml/sequence-evaluate-and-decide.md`](../uml/sequence-evaluate-and-decide.md).

---

## 5. Related design decisions

These are not counted among our patterns, but they use the same principles and may be asked about.

- **Decision policy (OCP, DIP).** `AssessmentService` depends on the `DecisionPolicy` interface; `StrictDecisionPolicy` (all mandatory criteria met) is the implementation, registered in `assessment.DecisionPolicyConfig`. A weighted-score policy would be a new class and one changed line in the configuration. This is the shape of the Strategy pattern (covered in class after this document was planned): `DecisionPolicy` is the Strategy, `StrictDecisionPolicy` the only ConcreteStrategy, `AssessmentService` the Context. We do not count it as one of our patterns, because there is only one strategy: a second, score-based policy would let optional criteria decide qualification, which desk research finding D-8 rules out.
- **Controlled state transitions (encapsulation).** `Assessment` changes status only through its own methods (`submit`, `startReview`, `decide`...), which check the allowed transitions; there is no public status setter.
- **Search filters (OCP).** Each search condition is a `SupplierFilter` object; a new filter is a new class.
- **Immutable criteria versions (encapsulation).** A published `CriteriaSetVersion` cannot be changed; editing copies it into a new draft (`copyAsDraft`).
