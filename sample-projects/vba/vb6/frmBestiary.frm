VERSION 5.00
Begin VB.Form frmBestiary
   Caption         =   "Bestiary of the cellar"
   ClientHeight    =   3195
   ClientLeft      =   60
   ClientTop       =   345
   ClientWidth     =   4680
   LinkTopic       =   "Form1"
   ScaleHeight     =   3195
   ScaleWidth      =   4680
   StartUpPosition =   3  'Windows Default
   Begin VB.CommandButton cmdRoll
      Caption         =   "Roll for the centaur"
      Height          =   495
      Left            =   120
      TabIndex        =   1
      Top             =   2520
      Width           =   1815
   End
   Begin VB.ListBox lstCreatures
      Height          =   2205
      Left            =   120
      TabIndex        =   0
      Top             =   120
      Width           =   4455
   End
End
Attribute VB_Name = "frmBestiary"
Attribute VB_GlobalNameSpace = False
Attribute VB_Creatable = False
Attribute VB_PredeclaredId = True
Attribute VB_Exposed = False
Option Explicit

Private Sub Form_Load()
    Dim beast As Variant
    For Each beast In BestiaryNames()
        lstCreatures.AddItem beast
    Next beast
End Sub

Private Sub cmdRoll_Click()
    ' The centaur gallops out of the stable when the roll beats ten.
    If RollForCentaur() > 10 Then
        MsgBox "The centaur gallops out of the stable"
    Else
        MsgBox "The centaur stays in its lair"
    End If
End Sub
