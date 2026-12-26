# Spec Delta

## MODIFIED Requirements

### Requirement: Use of activity colours
Activity colours SHALL only be used for the symbol of an activity, its bar in the totals, its part of the graph in the statistics and the choices in the activity form, never for text. The icon on a colour SHALL be `#FFFFFF` in light and `#1B1B1B` in dark. The name SHALL be shown next to the symbol, because some colours look similar with a colour vision deficiency.

#### Scenario: Entry of an activity
- **WHEN** an entry of "Sleep" is shown
- **THEN** its symbol has the colour of "Sleep", and its name has `onSurface`

#### Scenario: Graph
- **WHEN** "Sleep" is shown in the graph of the statistics
- **THEN** its part of each bar, or its line, has the colour of "Sleep"
