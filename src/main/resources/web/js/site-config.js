/*
 * ==========================================================================
 *  SkillBridge - editable site configuration
 *  Change your team, guide and institution details HERE. Every page reads
 *  from this one file (About page, footer, documentation title block).
 *  After editing, rebuild (mvn clean package) or just refresh if you are
 *  running from your IDE with resources served from the source folder.
 * ==========================================================================
 */
window.SITE_CONFIG = {
  projectName: "SkillBridge",
  projectTitle: "A Peer-to-Peer Skill Exchange and Collaborative Learning Platform",
  tagline: "Share What You Know. Learn What You Don't.",
  academicYear: "20XX - 20XX",
  course: "Object Oriented Programming with Java - Mini Project",

  institution: "Institution Name",
  department: "Department Name",
  projectGuide: {
    name: "Project Guide Name",
    designation: "Designation, Department"
  },

  team: [
    { name: "Student Name 1", rollNumber: "Roll Number", department: "Department", role: "Backend & Matching Engine" },
    { name: "Student Name 2", rollNumber: "Roll Number", department: "Department", role: "Frontend & UI/UX" },
    { name: "Student Name 3", rollNumber: "Roll Number", department: "Department", role: "Persistence & Testing" }
  ],

  contact: {
    email: "team@example.edu",
    location: "Campus address goes here",
    repository: "https://github.com/your-username/skillbridge"
  }
};
