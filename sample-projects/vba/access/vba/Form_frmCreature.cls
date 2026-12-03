VERSION 1.0 CLASS
BEGIN
  MultiUse = -1  'True
END
Attribute VB_Name = "Form_frmCreature"
Attribute VB_GlobalNameSpace = False
Attribute VB_Creatable = True
Attribute VB_PredeclaredId = True
Attribute VB_Exposed = False
Option Compare Database
Option Explicit

Private Sub Form_Open(Cancel As Integer)
    Me.Caption = "Creatures of the cellar"
End Sub

Private Sub cboCreatureType_AfterUpdate()
    If Me.cboCreatureType = ctMonstrosity Then
        Me.RecordSource = "qryCentaurStable"
    Else
        Me.RecordSource = "qryCreatures"
    End If
    Me.sfrmSpeeds.Form.Requery
End Sub

Private Sub cmdNew_Click()
    Dim created As Creature
    Set created = CreatureFacade.Create
    Me.txtName = created.Id.Value
End Sub
