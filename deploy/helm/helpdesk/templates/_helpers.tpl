{{- define "helpdesk.labels" -}}
app.kubernetes.io/part-of: helpdesk
app.kubernetes.io/version: {{ .Values.image.tag | quote }}
app.kubernetes.io/managed-by: {{ .Release.Service }}
{{- end }}
