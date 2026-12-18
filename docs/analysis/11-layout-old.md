# Layout of the old app (step F18, DEC Q256)

Read from the WinForms designer files in legacy-csharp/ (only spacing, no code).

## Distances
- The forms lay out their content in TableLayoutPanels whose first and last
  rows and columns are empty spacers of 10 px, so nothing touches the window
  edge: STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:136-145
  (tlpSettings: 10 px columns around and between the controls, 159 ff. rows),
  Forms/TemplateForm.Designer.cs:243-256 (templateOverviewTableLayouPanel:
  10 px rows between the buttons and at both ends).
- Between groups of controls the same 10 px spacer rows and columns are used;
  a few dense rows use 5 px (Forms/PathForm.Designer.cs:78-84).
- Controls keep the WinForms default margin of 3 px or set 0 or 2 px
  (TemplateForm.Designer.cs: 106 controls with Margin 0, 8 with 2).
- Tab pages have a padding of 3 px inside the tab control's border
  (MainForm.Designer.cs, TemplateForm.Designer.cs: Padding(3)).

## Proposal used in F18 (Q256 (a))
- One stylesheet: 10 px from every window and dialog edge, 10 px gaps in
  grids, tab content inside a border with 10 px padding.
- Buttons of one column share one width (TemplateForm: the overview buttons
  are anchored Left|Right in one column, so they have the column's width).
