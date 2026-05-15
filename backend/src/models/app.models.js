import mongoose from "mongoose";

const areaFields = {
  district: { type: String, default: "" },
  districtKey: { type: String, default: "", index: true },
  taluk: { type: String, default: "" },
  talukKey: { type: String, default: "", index: true },
  hobli: { type: String, default: "" },
  hobliKey: { type: String, default: "", index: true },
  gramPanchayat: { type: String, default: "" },
  gramPanchayatKey: { type: String, default: "", index: true },
  panchayatName: { type: String, default: "" },
  panchayatKey: { type: String, default: "", index: true }
};

const userSchema = new mongoose.Schema({
  _id: { type: String },
  name: { type: String, default: "" },
  phone: { type: String, default: "", index: true },
  email: { type: String, default: "", index: true },
  role: { type: String, default: "PEOPLE", index: true },
  status: { type: String, default: "ACTIVE", index: true },
  ...areaFields,
  approvedBy: { type: String, default: "" },
  approvedAt: { type: Number, default: 0 }
}, { timestamps: true });

const complaintSchema = new mongoose.Schema({
  title: { type: String, required: true, trim: true },
  description: { type: String, default: "" },
  wasteType: { type: String, default: "Mixed" },
  priority: { type: String, default: "MEDIUM", index: true },
  status: { type: String, default: "PENDING", index: true },
  assignmentStatus: { type: String, default: "PENDING", index: true },
  reporterId: { type: String, default: "", index: true },
  reporterLabel: { type: String, default: "Resident" },
  assignedDriverId: { type: String, default: "", index: true },
  assignedDriverName: { type: String, default: "" },
  assignmentId: { type: String, default: "" },
  latitude: { type: Number, default: 0 },
  longitude: { type: Number, default: 0 },
  imageBase64: { type: String, default: "" },
  beforeImageBase64: { type: String, default: "" },
  afterImageBase64: { type: String, default: "" },
  comments: { type: String, default: "" },
  rejectionReason: { type: String, default: "" },
  completionNotes: { type: String, default: "" },
  rejectedAt: { type: Number, default: 0 },
  completedAt: { type: Number, default: 0 },
  ...areaFields
}, { timestamps: true });

const assignmentSchema = new mongoose.Schema({
  reportId: { type: String, required: true, index: true },
  driverId: { type: String, required: true, index: true },
  driverName: { type: String, default: "" },
  status: { type: String, default: "PENDING", index: true },
  priority: { type: String, default: "MEDIUM" },
  assignedBy: { type: String, default: "" },
  assignedAt: { type: Number, default: () => Date.now() },
  acceptedAt: { type: Number, default: 0 },
  completedAt: { type: Number, default: 0 },
  notes: { type: String, default: "" },
  ...areaFields
}, { timestamps: true });

const notificationSchema = new mongoose.Schema({
  userId: { type: String, default: "", index: true },
  role: { type: String, default: "", index: true },
  title: { type: String, required: true },
  body: { type: String, default: "" },
  type: { type: String, default: "INFO" },
  read: { type: Boolean, default: false },
  ...areaFields
}, { timestamps: true });

const feedbackSchema = new mongoose.Schema({
  fromUserId: { type: String, default: "", index: true },
  fromName: { type: String, default: "" },
  targetDriverId: { type: String, default: "", index: true },
  targetDriverName: { type: String, default: "" },
  reportId: { type: String, default: "", index: true },
  rating: { type: Number, default: 0 },
  type: { type: String, default: "CITIZEN" },
  message: { type: String, required: true },
  status: { type: String, default: "OPEN", index: true },
  ...areaFields
}, { timestamps: true });

const trackingSchema = new mongoose.Schema({
  _id: { type: String },
  driverName: { type: String, default: "" },
  assignmentId: { type: String, default: "" },
  latitude: { type: Number, default: 0 },
  longitude: { type: Number, default: 0 },
  online: { type: Boolean, default: false },
  lastActiveAt: { type: Number, default: () => Date.now() },
  routePath: [{
    latitude: Number,
    longitude: Number,
    timestamp: Number
  }],
  ...areaFields
}, { timestamps: true });

function idTransform(_, ret) {
  ret.id = String(ret._id);
  delete ret._id;
  delete ret.__v;
  return ret;
}

[userSchema, complaintSchema, assignmentSchema, notificationSchema, feedbackSchema, trackingSchema].forEach((schema) => {
  schema.set("toJSON", { transform: idTransform });
});

export const User = mongoose.model("User", userSchema);
export const Complaint = mongoose.model("Complaint", complaintSchema);
export const Assignment = mongoose.model("Assignment", assignmentSchema);
export const AppNotification = mongoose.model("AppNotification", notificationSchema);
export const Feedback = mongoose.model("Feedback", feedbackSchema);
export const DriverTracking = mongoose.model("DriverTracking", trackingSchema);
