---
name: BundleGenerator
trigger_type: manual
agent: CodeActAgent
---

## Purpose  
This microagent is solely responsible for generating **transformer**, **enrichment**, and **validation** Java classes for a master-entity pipeline, based on DB rules & mapping.

## Context  
You will consume mapping data (master_fields + field_logic) and generate three classes per master:  
1. `<MasterName>Transformer.java` — handles field mapping & transformation  
2. `<MasterName>Enrichment.java` — handles enrichment logic (lookups, external API stubs)  
3. `<MasterName>Validation.java` — handles field validations  

## Instructions to the Agent  
- Read the **master_name**, **fields**, **logic** JSON payload provided by the user.  
- For each field in `fields`, generate code in Transformer.java where required:  
  - transformation logic if `transformation = true`  
  - mapping logic into `mapped_name`  
- Generate Enrichment.java only if `enrichment = true` for any field.  
  - For each such field, stub external calls with `TODO` comments if required.  
- Generate Validation.java where `validation = true`.  
  - Use standard checks: e.g., `UUID.fromString()`, `email regex`, `positive value`, enumerations`, etc.  
- Write each class under `src/main/java/com/integration_agent_be/transformers/` (or equivalent package) and create corresponding `src/test/java` unit tests.  
- After generating files, **commit and push** changes in a feature-branch named `auto/transformer-<masterName>` and open a Pull Request against `main`.  
- Provide in the PR description a summary of what was generated and how the rules were applied.