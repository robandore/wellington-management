
# Writing Samples

## 1. Unconventional Route

During a large-scale migration of 6.2 million records at Masabi, I took an unconventional approach when the original migration strategy proved unsuitable for our production environment.

The initial plan relied on triggering an existing CDC pipeline through scheduled batch updates to a relational database. However, configuration issues, missing database indexes, and increasing Kafka lag were affecting normal production traffic. With only a four-hour maintenance window available each week, I proposed a different approach: extracting small data batches into CSV files, which could be generated at any time without depending on SRE availability, and building a custom Kafka producer to feed them into the existing processing pipeline. I also introduced IO coroutines in the consumer to make better use of resources while handling calls to enrichment APIs. I made this proposal independently, and it was later approved by the architecture committee. This approach, together with other improvements, contributed to increasing migration throughput by approximately 17 times, reaching 1.5 million records per hour.

## 2. Intense Focus and Growth

Continuing with the migration project I mentioned earlier, it turned out to be much more challenging than expected. What was initially planned as a four-week project ended up taking sixteen. I faced one unexpected problem after another, and each required me to stop, reassess, make changes, and often wait another week for the next migration window. Keeping the project moving required persistence, flexibility, and collaboration across different teams.

This experience taught me that pressure to provide quick estimates does not always allow us to account for hidden complexities, even in systems that appear to be working well in production. I also learned that changing direction, even when it means leaving previous work behind, is sometimes the right thing to do. Most importantly, making problems visible helps different teams work together to find solutions. I learned that persistence is not about sticking to the original plan, but about staying committed to the outcome.

## 3. Joining a Complex Team or Project

When joining a new team or project, I usually start by looking for onboarding documentation in the company's wiki and learning the fundamentals of the business. At the same time, I get the project running locally, review its tests, debug parts of the code, and identify the main development and architectural patterns. I also pay attention to how the team works and interacts. I don't mind asking questions, but I prefer to do some research first so I can ask more informed and specific questions.

Once I have some context, I look for small, low-risk tasks that I can handle independently. As I become more familiar with the system, its dependencies, and the impact of my changes, I gradually take on more complex responsibilities. My approach is pragmatic: I first adapt to the existing ways of working and try to understand the reasons behind them rather than suggesting changes too early. After a few months, once I have a clearer picture of the environment, I can identify opportunities for improvement and bring them forward with a better understanding of their potential impact.
